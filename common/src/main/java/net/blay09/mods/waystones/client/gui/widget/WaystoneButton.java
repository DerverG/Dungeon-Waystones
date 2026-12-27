package net.blay09.mods.waystones.client.gui.widget;

import com.mojang.blaze3d.systems.RenderSystem;
import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystoneTypes;
import net.blay09.mods.waystones.api.WaystoneVisibility;
import net.blay09.mods.waystones.api.requirement.WarpRequirement;
import net.blay09.mods.waystones.client.requirement.RequirementClientRegistry;
import net.blay09.mods.waystones.compat.dungeon.DungeonMapClientIntegration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class WaystoneButton extends AbstractWaystoneButton {

    private final WarpRequirement warpRequirement;

    public WaystoneButton(int x, int y, int width, Waystone waystone, WarpRequirement warpRequirement, OnPress pressable) {
        super(x, y, width, waystone, pressable);
        final var player = Minecraft.getInstance().player;
        this.warpRequirement = warpRequirement;
        if (player == null) {
            active = false;
        } else if (!warpRequirement.canAfford(player) && !player.getAbilities().instabuild) {
            active = false;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 1 && isMouseOver(mouseX, mouseY) && DungeonMapClientIntegration.canOpenMap()) {
            if (DungeonMapClientIntegration.openMap(
                    waystone.getDimension(),
                    waystone.getPos().getX() + 0.5,
                    waystone.getPos().getZ() + 0.5)) {
                playDownSound(Minecraft.getInstance().getSoundManager());
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidget(guiGraphics, mouseX, mouseY, partialTicks);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        renderDimensionOverlay(guiGraphics);
        renderDistance(guiGraphics);
        renderRequirements(warpRequirement, guiGraphics, mouseX, mouseY, partialTicks);
    }

    private void renderDistance(GuiGraphics guiGraphics) {
        final var font = Minecraft.getInstance().font;
        final var player = Minecraft.getInstance().player;

        if (player != null && waystone.getDimension() == player.level().dimension() && isActive()) {
            int distance = (int) Math.sqrt(player.distanceToSqr(waystone.getPos().getCenter()));
            String distanceStr;
            if (distance < 10000 && (font.width(getMessage()) < 120 || distance < 1000)) {
                distanceStr = distance + "m";
            } else {
                distanceStr = String.format("%.1f", distance / 1000f).replace(",0", "").replace(".0", "") + "km";
            }
            int xOffset = getWidth() - font.width(distanceStr);
            guiGraphics.drawString(font, distanceStr, getX() + xOffset - 4, getY() + 6, 0xFFFFFF);
        }
    }

    @SuppressWarnings("unchecked")
    private <T extends WarpRequirement> void renderRequirements(T requirement, GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        final var font = Minecraft.getInstance().font;
        final var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        final var renderer = RequirementClientRegistry.getRenderer((Class<T>) requirement.getClass());
        boolean hoveringRequirement = false;
        if (renderer != null) {
            renderer.renderWidget(player, requirement, guiGraphics, mouseX, mouseY, partialTicks, getX() + 2, getY() + 2);
            hoveringRequirement = isHovered && mouseX < getX() + 2 + renderer.getWidth(player, requirement);
        }

        if (isHovered) {
            final List<Component> tooltip = new ArrayList<>();
            if (hoveringRequirement) {
                warpRequirement.appendHoverText(player, tooltip);
            }
            if (WaystoneTypes.WAYSTONE.equals(waystone.getWaystoneType())) {
                final var visibility = waystone.getVisibility();
                tooltip.add(Component.translatable("gui.waystones.waystone_settings.visibility." + visibility.name().toLowerCase(Locale.ROOT))
                        .withStyle(getVisibilityFormatting(visibility)));
            }
            if (DungeonMapClientIntegration.canOpenMap()) {
                tooltip.add(Component.translatable("tooltip.waystones.right_click_open_map").withStyle(ChatFormatting.DARK_GRAY));
            }
            if (!tooltip.isEmpty()) {
                guiGraphics.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY + font.lineHeight);
            }
        }
    }

    private static ChatFormatting getVisibilityFormatting(WaystoneVisibility visibility) {
        return switch (visibility) {
            case GLOBAL -> ChatFormatting.GOLD;
            case PARTY -> ChatFormatting.AQUA;
            case PARTY_AND_ALLIES -> ChatFormatting.GREEN;
            case ACTIVATION -> ChatFormatting.LIGHT_PURPLE;
            case TEAM -> ChatFormatting.RED;
            default -> ChatFormatting.GRAY;
        };
    }

}
