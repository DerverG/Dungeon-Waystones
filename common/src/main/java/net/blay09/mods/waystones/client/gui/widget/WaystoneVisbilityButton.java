package net.blay09.mods.waystones.client.gui.widget;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.waystones.api.WaystoneVisibility;
import net.blay09.mods.waystones.compat.Compat;
import net.blay09.mods.waystones.compat.dungeon.DungeonPartyIntegration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

import static net.blay09.mods.waystones.Waystones.id;

public class WaystoneVisbilityButton extends Button {

    private final WidgetSprites ACTIVATION_SPRITES = new WidgetSprites(
            id("edit_waystone/visibility/visibility_button_activation"),
            id("edit_waystone/visibility/visibility_button_activation_highlighted"));
    private final WidgetSprites GLOBAL_SPRITES = new WidgetSprites(
            id("edit_waystone/visibility/visibility_button_global"),
            id("edit_waystone/visibility/visibility_button_global_highlighted"));
    private final WidgetSprites TEAM_SPRITES = new WidgetSprites(
            id("edit_waystone/visibility/visibility_team_button"),
            id("edit_waystone/visibility/visibility_team_button_highlighted"));
    private final WidgetSprites SHARD_ONLY_SPRITES = new WidgetSprites(
            id("edit_waystone/visibility/visibility_button_shard_only"),
            id("edit_waystone/visibility/visibility_button_shard_only_highlighted"));
    private final WidgetSprites SHARESTONE_SPRITES = new WidgetSprites(
            id("edit_waystone/visibility/visibility_button_sharestone"),
            id("edit_waystone/visibility/visibility_button_sharestone_highlighted"));
    private final WidgetSprites BLANK_BUTTON_SPRITES = new WidgetSprites(
            id("widgets/small_button_blank"),
            id("widgets/small_button_blank_highlighted"));
    private static final ResourceLocation COMMUNITY_HUBS_ICON = id("groups/community_hubs");

    private final List<WaystoneVisibility> options;
    private final boolean canEdit;
    private WaystoneVisibility visibility;

    public WaystoneVisbilityButton(int x, int y, WaystoneVisibility visibility, List<WaystoneVisibility> options, boolean canEdit) {
        super(x, y, 18, 18, Component.empty(), button -> {
        }, Button.DEFAULT_NARRATION);
        this.options = options;
        this.visibility = visibility;
        this.canEdit = canEdit;
        updateTooltip();
    }

    @Override
    public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partial) {
        if (visibility == WaystoneVisibility.PARTY_AND_ALLIES) {
            final var bgSprite = BLANK_BUTTON_SPRITES.get(this.isActive(), this.isHoveredOrFocused());
            guiGraphics.blitSprite(bgSprite, getX(), getY(), 20, 20);
            guiGraphics.blitSprite(COMMUNITY_HUBS_ICON, getX() + 2, getY() + 2, 16, 16);
        } else {
            final var sprite = getSprites().get(this.isActive(), this.isHoveredOrFocused());
            guiGraphics.blitSprite(sprite, getX(), getY(), 20, 20);
        }
    }

    private void updateTooltip() {
        // WaystoneEditScreen already renders the visibility label next to this button, so only show actionable warnings/notes.
        final var lines = new java.util.ArrayList<Component>();
        if (visibility == WaystoneVisibility.GLOBAL && canEdit) {
            lines.add(Component.translatable("tooltip.waystones.visibility.global_op_warning").withStyle(ChatFormatting.GOLD));
        }
        if (visibility.isLegacy()) {
            lines.add(Component.translatable("tooltip.waystones.visibility.legacy_reconfigure").withStyle(ChatFormatting.RED));
        }
        if (visibility.isPartyShared() && !Balm.isModLoaded(Compat.DUNGEON_PARTY) && !DungeonPartyIntegration.isClientAvailable()) {
            lines.add(Component.translatable("tooltip.waystones.visibility.party_mod_missing").withStyle(ChatFormatting.GRAY));
        }
        if (!canEdit) {
            lines.add(Component.translatable("tooltip.waystones.edit_restricted").withStyle(ChatFormatting.RED));
        }
        if (lines.isEmpty()) {
            setTooltip(null);
            return;
        }
        final var tooltip = Component.empty();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                tooltip.append("\n");
            }
            tooltip.append(lines.get(i));
        }
        setTooltip(Tooltip.create(tooltip));
    }

    public WaystoneVisibility getVisibility() {
        return visibility;
    }

    private WidgetSprites getSprites() {
        return switch (visibility) {
            case ACTIVATION -> ACTIVATION_SPRITES;
            case GLOBAL -> GLOBAL_SPRITES;
            case TEAM, PARTY, PARTY_AND_ALLIES -> TEAM_SPRITES;
            case SHARD_ONLY -> SHARD_ONLY_SPRITES;
            case ORANGE_SHARESTONE, GRAY_SHARESTONE, LIGHT_GRAY_SHARESTONE, BLACK_SHARESTONE, RED_SHARESTONE, GREEN_SHARESTONE, BROWN_SHARESTONE,
                 BLUE_SHARESTONE, PURPLE_SHARESTONE, CYAN_SHARESTONE, PINK_SHARESTONE, LIME_SHARESTONE, YELLOW_SHARESTONE, LIGHT_BLUE_SHARESTONE,
                 MAGENTA_SHARESTONE -> SHARESTONE_SPRITES;
        };
    }

    @Override
    public void onPress() {
        if (canEdit && !options.isEmpty()) {
            final var index = options.indexOf(visibility);
            visibility = index < 0 ? options.getFirst() : options.get((index + 1) % options.size());
            updateTooltip();
        }
    }
}
