package com.kingsandmonsters.item;

import org.jetbrains.annotations.Nullable;
import com.kingsandmonsters.ClientConfig;

import com.kingsandmonsters.client.item.OgreKingsClubRenderer;
import com.kingsandmonsters.compat.bettercombat.BetterCombatClubCompat;
import com.kingsandmonsters.compat.bettercombat.BetterCombatClubClientCompat;
import com.kingsandmonsters.enchantment.ModEnchantments;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import com.kingsandmonsters.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import software.bernie.geckolib.animatable.GeoItem;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;
import java.util.List;

public final class OgreKingsClubItem extends Item implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public OgreKingsClubItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(ModItems.BOG_IRON_INGOT.get()) || super.isValidRepairItem(stack, repairCandidate);
    }

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        return 15;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == Enchantments.UNBREAKING
                || enchantment == Enchantments.MENDING
                || enchantment == Enchantments.SWEEPING_EDGE
                || enchantment == Enchantments.KNOCKBACK
                || enchantment == Enchantments.SMITE
                || enchantment == ModEnchantments.TYRANT.get();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (level.isClientSide && ModList.get().isLoaded("bettercombat")) {
            BetterCombatClubClientCompat.playSlam(player);
        }

        if (player instanceof ServerPlayer serverPlayer) {
            OgreKingsClubEvents.beginSlam(serverPlayer);
            player.getCooldowns().addCooldown(this, OgreKingsClubEvents.COOLDOWN_TICKS);
            ItemUtil.hurt(stack, 1, player, ItemUtil.slotForHand(hand));
            if (ModList.get().isLoaded("bettercombat")) {
                BetterCombatClubCompat.playSlam(serverPlayer);
            } else {
                player.swing(hand, true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level,
                                List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (!ClientConfig.showCustomTooltips()) return;
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("tooltip.kingsandmonsters.ogre_kings_club.ability").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.kingsandmonsters.right_click").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.kingsandmonsters.ogre_kings_club.damage")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.kingsandmonsters.ogre_kings_club.launch")
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("tooltip.kingsandmonsters.ogre_kings_club.cooldown").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private OgreKingsClubRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new OgreKingsClubRenderer();
                }
                return renderer;
            }
        });
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        // Player attacks are driven by Better Combat's built-in mace animation set.
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
