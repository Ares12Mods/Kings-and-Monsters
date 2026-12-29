package com.kingsandmonsters.client;

import com.kingsandmonsters.network.GuardDialoguePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class GuardDialogueScreen extends CinematicDialogueScreen {
    private final GuardDialoguePayload dialogue;

    private GuardDialogueScreen(GuardDialoguePayload dialogue) {
        super(Component.translatable("entity.kingsandmonsters.ogre_guard"));
        this.dialogue = dialogue;
    }

    public static void open(GuardDialoguePayload dialogue) {
        Minecraft client = Minecraft.getInstance();
        if (client.level != null && client.level.getEntity(dialogue.guardId()) != null
                && client.screen == null) {
            client.setScreen(new GuardDialogueScreen(dialogue));
        }
    }

    @Override
    protected int giverId() {
        return dialogue.guardId();
    }

    @Override
    protected Component speakerName() {
        // Any ogre can take the first toll, so speak as whoever took it.
        Minecraft client = Minecraft.getInstance();
        var speaker = client.level == null ? null : client.level.getEntity(dialogue.guardId());
        return speaker != null ? speaker.getDisplayName() : getTitle();
    }

    @Override
    protected Component line() {
        String key = dialogue.trusted() ? "trusted" : dialogue.paid() ? "paid" : "warning";
        if (!dialogue.trusted() && dialogue.boss() != GuardDialoguePayload.KING) {
            key += dialogue.boss() == GuardDialoguePayload.SPEAKER ? "_captain" : "_camp";
        }
        return Component.translatable("dialogue.kingsandmonsters.gate_guard." + key);
    }

    @Override
    protected void buildOptions() {
        option(Component.translatable("gui.done"), button -> onClose());
    }
}
