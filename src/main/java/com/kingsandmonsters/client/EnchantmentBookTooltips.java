package com.kingsandmonsters.client;

import com.kingsandmonsters.ClientConfig;
import com.kingsandmonsters.KingsAndMonsters;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Says what the mod's enchantments do, under their names on enchanted books. When turned off in the
 * client config nothing is touched, so a mod like Enchantment Descriptions shows them its own way.
 */
@EventBusSubscriber(modid = KingsAndMonsters.MODID, value = Dist.CLIENT)
public final class EnchantmentBookTooltips {
    private static final int WRAP = 38;

    private EnchantmentBookTooltips() {}

    // Last, so that another mod's copy of the same description is already there to be replaced.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onTooltip(ItemTooltipEvent event) {
        if (ClientConfig.showEnchantmentDescriptions()) {
            describe(event.getItemStack(), event.getToolTip());
        }
    }

    public static void describe(ItemStack stack, List<Component> tooltip) {
        ItemEnchantments stored = stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Holder<Enchantment> enchantment : stored.keySet()) {
            var key = enchantment.unwrapKey().orElse(null);
            if (key == null || !key.location().getNamespace().equals(KingsAndMonsters.MODID)) {
                continue;
            }
            String name = "enchantment." + KingsAndMonsters.MODID + "." + key.location().getPath();
            String description = name + ".desc";
            if (!Language.getInstance().has(description)) {
                continue;
            }
            tooltip.removeIf(line -> mentions(line, description));
            // The book's short "When used" line says it already; the long paragraph would only repeat it.
            String shortLine = "tooltip." + KingsAndMonsters.MODID + ".enchantment." + key.location().getPath();
            if (Language.getInstance().has(shortLine) || Language.getInstance().has(shortLine + ".1")) {
                continue;
            }
            int at = tooltip.size();
            for (int i = 0; i < tooltip.size(); i++) {
                if (mentions(tooltip.get(i), name)) {
                    at = i + 1;
                    break;
                }
            }
            for (String line : wrap(Language.getInstance().getOrDefault(description))) {
                tooltip.add(at++, Component.literal(" " + line).withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }

    private static boolean mentions(Component line, String key) {
        if (line.getContents() instanceof TranslatableContents translatable) {
            if (translatable.getKey().equals(key)) {
                return true;
            }
            for (Object argument : translatable.getArgs()) {
                if (argument instanceof Component component && mentions(component, key)) {
                    return true;
                }
            }
        }
        return line.getSiblings().stream().anyMatch(sibling -> mentions(sibling, key));
    }

    static List<String> wrap(String text) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && line.length() + 1 + word.length() > WRAP) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) {
                line.append(' ');
            }
            line.append(word);
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }
}
