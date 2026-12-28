package net.blay09.mods.waystones.client.gui.widget;

import com.mojang.blaze3d.systems.RenderSystem;
import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystoneGroups;
import net.blay09.mods.waystones.api.WaystoneTypes;
import net.blay09.mods.waystones.api.WaystoneVisibility;
import net.blay09.mods.waystones.api.requirement.WarpRequirement;
import net.blay09.mods.waystones.client.requirement.RequirementClientRegistry;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class WaystoneButton extends AbstractWaystoneButton {

    private static final int VISIBILITY_ICON_SIZE = 12;

    private final WarpRequirement warpRequirement;

    public WaystoneButton(int x, int y, int width, Waystone waystone, WarpRequirement warpRequirement, OnPress pressable) {
        super(x, y, width, waystone, pressable);
        final var player = Minecraft.getInstance().player;
        this.warpRequirement = warpRequirement;
        if (player == null) {
            active = false;
        } else if (!WaystonesConfig.getActive().teleports.allowDimensionalTeleport
                && !waystone.getDimension().equals(player.level().dimension())) {
            active = false;
        } else if (!warpRequirement.canAfford(player) && !player.getAbilities().instabuild) {
            active = false;
        }
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        super.renderWidget(guiGraphics, mouseX, mouseY, partialTicks);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        renderDimensionOverlay(guiGraphics);
        renderDistance(guiGraphics);
        renderRequirementsAndVisibility(warpRequirement, guiGraphics, mouseX, mouseY, partialTicks);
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
    private <T extends WarpRequirement> void renderRequirementsAndVisibility(T requirement, GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
        final var font = Minecraft.getInstance().font;
        final var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        final var renderer = RequirementClientRegistry.getRenderer((Class<T>) requirement.getClass());
        int reqWidth = 0;
        if (renderer != null) {
            renderer.renderWidget(player, requirement, guiGraphics, mouseX, mouseY, partialTicks, getX() + 2, getY() + 2);
            reqWidth = renderer.getWidth(player, requirement);
        }

        final @Nullable ResourceLocation visIcon = WaystoneTypes.WAYSTONE.equals(waystone.getWaystoneType())
                ? getVisibilityIcon(waystone.getVisibility())
                : null;
        final int visX = getX() + 2 + (reqWidth > 0 ? reqWidth + 2 : 2);
        final int visY = getY() + 4;
        if (visIcon != null) {
            if (waystone.getVisibility() == WaystoneVisibility.TEAM) {
                guiGraphics.setColor(1f, 0.4f, 0.4f, 1f);
            }
            guiGraphics.blitSprite(visIcon, visX, visY, VISIBILITY_ICON_SIZE, VISIBILITY_ICON_SIZE);
            guiGraphics.setColor(1f, 1f, 1f, 1f);
        }

        if (!isHovered) {
            return;
        }

        final boolean hoveringRequirement = renderer != null && reqWidth > 0
                && mouseX >= getX() + 2 && mouseX < getX() + 2 + reqWidth;
        if (hoveringRequirement) {
            final List<Component> tooltip = new ArrayList<>();
            warpRequirement.appendHoverText(player, tooltip);
            if (!tooltip.isEmpty()) {
                guiGraphics.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY + font.lineHeight);
            }
            return;
        }

        final boolean hoveringVisibility = visIcon != null
                && mouseX >= visX && mouseX <= visX + VISIBILITY_ICON_SIZE
                && mouseY >= visY && mouseY <= visY + VISIBILITY_ICON_SIZE;
        if (hoveringVisibility) {
            final var visibility = waystone.getVisibility();
            final List<Component> tooltip = List.of(
                    Component.translatable("gui.waystones.waystone_settings.visibility." + visibility.name().toLowerCase(Locale.ROOT))
                            .withStyle(getVisibilityFormatting(visibility)));
            guiGraphics.renderTooltip(font, tooltip, Optional.empty(), mouseX, mouseY + font.lineHeight);
        }
    }

    @Nullable
    private static ResourceLocation getVisibilityIcon(WaystoneVisibility visibility) {
        return switch (visibility) {
            case GLOBAL -> WaystoneGroups.GLOBAL_ICON;
            case PARTY -> WaystoneGroups.TEAM_ICON;
            case PARTY_AND_ALLIES -> WaystoneGroups.COMMUNITY_HUBS_ICON;
            case ACTIVATION -> WaystoneGroups.PLAYERS_ICON;
            case TEAM -> WaystoneGroups.TEAM_ICON;
            default -> null;
        };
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
