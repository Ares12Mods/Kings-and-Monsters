package com.kingsandmonsters.client;

import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.guild.GuildData;
import com.kingsandmonsters.network.GuildStatePayload;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The guild menu: your members, the players you can invite, and any invite waiting for you. */
@EventBusSubscriber(modid = KingsAndMonsters.MODID, value = Dist.CLIENT)
public final class GuildScreen extends Screen {
    public static final KeyMapping OPEN_KEY = new KeyMapping("key.kingsandmonsters.open_guild",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P, "key.categories.kingsandmonsters");
    private static final int ROW = 22;
    private static final int WIDTH = 230;
    private static final int MAX_ROWS = 5;
    private static final int PAD = 10;
    private static final int HEADING = 16;
    private static final int TITLE_BAR = 30;
    private static final int GOLD = 0xFFE6C24A;
    private static final int SWATCH = 16;
    private static final int SWATCH_STEP = 19;
    private int swatchY = -1;
    private int panelTop;
    private int panelHeight;
    private EditBox nameBox;
    private String typedName = "";

    private GuildStatePayload state;
    private final List<Row> rows = new ArrayList<>();

    private record Row(Component text, UUID player, int y, int color) {}

    private GuildScreen(GuildStatePayload state) {
        super(Component.translatable("screen.kingsandmonsters.guild"));
        this.state = state;
    }

    public static void receive(GuildStatePayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof GuildScreen screen) {
            screen.state = payload;
            screen.rebuildWidgets();
        } else if (payload.open() && minecraft.screen == null) {
            minecraft.setScreen(new GuildScreen(payload));
        }
    }

    // Before the game reads its own keys: P is also vanilla's Social Interactions, which this takes over.
    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        while (OPEN_KEY.consumeClick()) {
            KeyMapping social = minecraft.options.keySocialInteractions;
            if (social.getKey().equals(OPEN_KEY.getKey())) {
                while (social.consumeClick()) {
                    // swallowed
                }
            }
            if (minecraft.player != null && minecraft.screen == null) {
                minecraft.player.connection.sendCommand("guild menu");
            }
        }
    }

    @Override
    protected void init() {
        rows.clear();
        nameBox = null;
        var connection = minecraft.player.connection;
        UUID me = minecraft.player.getUUID();

        List<UUID> memberIds = state.members().stream().map(GuildStatePayload.Member::id).toList();
        List<UUID> others = new ArrayList<>();
        for (PlayerInfo info : connection.getOnlinePlayers()) {
            UUID id = info.getProfile().getId();
            if (!id.equals(me) && !memberIds.contains(id) && others.size() < MAX_ROWS) {
                others.add(id);
            }
        }
        // You first, then the rest of the guild.
        List<UUID> members = new ArrayList<>(memberIds);
        members.sort((a, b) -> Boolean.compare(!a.equals(me), !b.equals(me)));
        if (members.isEmpty()) {
            members.add(me);
        }

        boolean leading = state.leader().map(me::equals).orElse(false);
        boolean mayInvite = leading && state.members().size() < GuildData.MAX_MEMBERS;
        int inviteBlock = state.invites().isEmpty() ? 0 : HEADING + Math.min(state.invites().size(), 2) * ROW;
        int memberBlock = HEADING + Math.min(members.size(), MAX_ROWS) * ROW
                + (state.members().isEmpty() ? HEADING + ROW : 0);
        int otherBlock = HEADING + Math.max(1, others.size()) * ROW;
        int footer = state.members().isEmpty() ? PAD : 20 + PAD * 2;
        int colorBlock = leading ? HEADING + SWATCH + 6 : 0;
        panelHeight = TITLE_BAR + inviteBlock + memberBlock + otherBlock + colorBlock + footer;
        panelTop = Math.max(4, (height - panelHeight) / 2);
        int left = (width - WIDTH) / 2 + PAD;
        int y = panelTop + TITLE_BAR;

        if (!state.invites().isEmpty()) {
            y = heading(y, "screen.kingsandmonsters.guild.invitation");
            for (UUID host : state.invites().subList(0, Math.min(state.invites().size(), 2))) {
                y = player(left, y, host, name(host), "screen.kingsandmonsters.guild.accept",
                        "guild accept " + name(host).getString());
            }
        }
        y = heading(y, state.members().isEmpty() ? "screen.kingsandmonsters.guild.none"
                : "screen.kingsandmonsters.guild.members");
        for (UUID member : members.subList(0, Math.min(members.size(), MAX_ROWS))) {
            Component label = name(member);
            if (state.leader().map(member::equals).orElse(false)) {
                label = Component.translatable("screen.kingsandmonsters.guild.leader", label);
            }
            if (member.equals(me)) {
                label = Component.translatable("screen.kingsandmonsters.guild.you", label);
            }
            boolean kickable = leading && !member.equals(me);
            y = player(left, y, member, label, kickable ? "screen.kingsandmonsters.guild.kick" : null,
                    "guild kick " + name(member).getString());
        }
        if (state.members().isEmpty()) {
            y = heading(y, "screen.kingsandmonsters.guild.found");
            // Kept across refreshes, so a player joining doesn't wipe a half-typed name.
            nameBox = new EditBox(font, left, y + 1, WIDTH - PAD * 2 - 62, 18,
                    Component.translatable("screen.kingsandmonsters.guild.name"));
            nameBox.setMaxLength(GuildData.MAX_NAME);
            nameBox.setHint(Component.translatable("screen.kingsandmonsters.guild.name"));
            nameBox.setValue(typedName);
            nameBox.setResponder(value -> typedName = value);
            addRenderableWidget(nameBox);
            addRenderableWidget(Button.builder(Component.translatable("screen.kingsandmonsters.guild.create"),
                    button -> create()).bounds(left + WIDTH - PAD * 2 - 58, y + 1, 56, 18).build());
            y += ROW;
        }
        y = heading(y, "screen.kingsandmonsters.guild.online");
        for (UUID other : others) {
            y = player(left, y, other, name(other), mayInvite ? "screen.kingsandmonsters.guild.invite" : null,
                    "guild invite " + name(other).getString());
        }
        if (others.isEmpty()) {
            rows.add(new Row(Component.translatable("screen.kingsandmonsters.guild.alone"), null, y, 0xFF8F8F8F));
            y += ROW;
        }
        swatchY = -1;
        if (leading) {
            y = heading(y, "screen.kingsandmonsters.guild.color");
            swatchY = y;
            y += SWATCH + 6;
        }
        if (!state.members().isEmpty()) {
            addRenderableWidget(Button.builder(Component.translatable("screen.kingsandmonsters.guild.leave"),
                    button -> connection.sendCommand("guild leave")).bounds(left, y + PAD, WIDTH - PAD * 2, 20).build());
        }
    }

    private int accent() {
        return state.members().isEmpty() ? GOLD : 0xFF000000 | state.color();
    }

    private int accentDim() {
        int color = accent();
        return 0xFF000000 | ((color >> 16 & 0xFF) * 3 / 4) << 16 | ((color >> 8 & 0xFF) * 3 / 4) << 8
                | (color & 0xFF) * 3 / 4;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = (int) Math.floor((mouseX - (width - WIDTH) / 2 - PAD) / SWATCH_STEP);
        if (button == 0 && swatchY >= 0 && mouseY >= swatchY && mouseY < swatchY + SWATCH
                && index >= 0 && index < GuildData.PALETTE.size()) {
            minecraft.player.connection.sendCommand("guild color " + GuildData.PALETTE.get(index).getName());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void create() {
        if (GuildData.clean(typedName) != null) {
            minecraft.player.connection.sendCommand("guild create " + typedName.trim());
        }
    }

    private int heading(int y, String key) {
        rows.add(new Row(Component.translatable(key), null, y, accent()));
        return y + HEADING;
    }

    private int player(int left, int y, UUID id, Component label, String buttonKey, String command) {
        rows.add(new Row(label, id, y, 0xFFFFFFFF));
        if (buttonKey != null) {
            addRenderableWidget(Button.builder(Component.translatable(buttonKey),
                    button -> minecraft.player.connection.sendCommand(command))
                    .bounds(left + WIDTH - PAD * 2 - 58, y + 1, 56, 18).build());
        }
        return y + ROW;
    }

    private Component name(UUID id) {
        PlayerInfo info = minecraft.player.connection.getPlayerInfo(id);
        if (info != null) {
            return Component.literal(info.getProfile().getName());
        }
        return state.members().stream().filter(member -> member.id().equals(id)).findFirst()
                .<Component>map(member -> Component.literal(member.name()))
                .orElseGet(() -> Component.translatable("screen.kingsandmonsters.guild.offline"));
    }

    // The panel is part of the background, so the buttons draw on top of it.
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = (width - WIDTH) / 2;
        int bottom = panelTop + panelHeight;
        graphics.fill(left - 2, panelTop - 2, left + WIDTH + 2, bottom + 2, 0xFF000000);
        graphics.fill(left - 1, panelTop - 1, left + WIDTH + 1, bottom + 1, accentDim());
        graphics.fill(left, panelTop, left + WIDTH, bottom, 0xF01B1712);
        graphics.fill(left, panelTop, left + WIDTH, panelTop + TITLE_BAR - 4, 0xFF2B2318);
        graphics.fill(left, panelTop + TITLE_BAR - 4, left + WIDTH, panelTop + TITLE_BAR - 3, accentDim());
        if (swatchY >= 0) {
            int x = left + PAD;
            for (ChatFormatting color : GuildData.PALETTE) {
                int rgb = GuildData.rgb(color);
                // The picked one gets a white frame.
                graphics.fill(x - 1, swatchY - 1, x + SWATCH + 1, swatchY + SWATCH + 1,
                        rgb == state.color() ? 0xFFFFFFFF : 0xFF000000);
                graphics.fill(x, swatchY, x + SWATCH, swatchY + SWATCH, 0xFF000000 | rgb);
                x += SWATCH_STEP;
            }
        }
        for (Row row : rows) {
            if (row.player() != null) {
                graphics.fill(left + PAD - 2, row.y(), left + WIDTH - PAD + 2, row.y() + ROW - 2, 0x40FFFFFF);
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, state.guild().isEmpty() ? title : Component.literal(state.guild()),
                width / 2, panelTop + 8, accent());
        int left = (width - WIDTH) / 2 + PAD;
        for (Row row : rows) {
            if (row.player() == null) {
                graphics.drawString(font, row.text(), left, row.y() + 3, row.color());
                continue;
            }
            PlayerInfo info = minecraft.player.connection.getPlayerInfo(row.player());
            if (info != null) {
                PlayerFaceRenderer.draw(graphics, info.getSkin(), left + 2, row.y() + 2, 16);
            }
            graphics.drawString(font, row.text(), left + 24, row.y() + 6, row.color());
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (nameBox != null && nameBox.isFocused()) {
            // Typing a name: P is just a letter here, and Enter creates.
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                create();
                return true;
            }
        } else if (OPEN_KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
