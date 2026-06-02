package net.arm.client.gui;

import net.arm.client.ArmEventClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static net.arm.client.gui.EventColorPickerWidget.isOpen;

public class EventConfigScreen extends Screen {

    private static final int REF_W = 3840;
    private static final int REF_H = 2160;

    private final float MIN_SCALE = 0.5f;
    private final float MAX_SCALE = 3.0f;
    private boolean draggingScaleSlider = false;

    private long lastRenderTime = 0;
    private final List<ToggleButton> toggleButtons = new ArrayList<>();

    private final CustomInputField nameField = new CustomInputField(1939, 1131, 380, 50, "Новая Метка", "", false);
    private final CustomInputField fieldX = new CustomInputField(1939, 1186, 110, 50, "0", "X: ", true);
    private final CustomInputField fieldY = new CustomInputField(2074, 1186, 110, 50, "0", "Y: ", true);
    private final CustomInputField fieldZ = new CustomInputField(2209, 1186, 110, 50, "0", "Z: ", true);

    private final EventColorPickerWidget colorPicker = new EventColorPickerWidget();

    private boolean isClosing = false;
    private float fadeProgress = 1.0f;
    private Screen pendingScreen = null;

    private float scrollOffset = 0.0f;

    private final List<Integer> selectedMarkerIndices = new ArrayList<>();
    private boolean isDraggingInList = false;
    private final Set<Integer> draggedIndices = new HashSet<>();

    private float deleteButtonFade = 0.0f;

    public EventConfigScreen(MutableText настройки) {
        super(Text.literal("Event Config"));
        this.colorPicker.setColor(0xFF00E3D2);
    }

    @Override
    protected void init() {
        toggleButtons.clear();
        isClosing = false;
        fadeProgress = 1.0f;

        toggleButtons.add(new ToggleButton(864,
                () -> ArmEventClient.config.isEventEnabled,
                (val) -> ArmEventClient.config.isEventEnabled = val
        ));

        toggleButtons.add(new ToggleButton(935,
                () -> ArmEventClient.config.isAutoMarkersEnabled,
                (val) -> ArmEventClient.config.isAutoMarkersEnabled = val
        ));

        for (ToggleButton btn : toggleButtons) {
            btn.initProgress();
        }
    }

    private int modifyAlpha(int color, float alpha) {
        int a = (color >> 24) & 0xFF;
        if (a == 0) a = 255;
        int newAlpha = (int) (a * alpha);
        return (color & 0x00FFFFFF) | (newAlpha << 24);
    }

    @Override
    public void close() {
        if (!isClosing) {
            isClosing = true;
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);

        long currentTime = System.currentTimeMillis();
        if (lastRenderTime == 0) lastRenderTime = currentTime;
        float elapsedSec = (currentTime - lastRenderTime) / 1000f;
        lastRenderTime = currentTime;

        if (elapsedSec > 0.1f) elapsedSec = 0.1f;

        float fadeSpeed = 5.0f;
        if (isClosing) {
            fadeProgress = Math.max(0.0f, fadeProgress - elapsedSec * fadeSpeed);
            if (fadeProgress <= 0.0f) {
                if (this.client != null && pendingScreen != null) {
                    this.client.setScreen(pendingScreen);
                } else {
                    super.close();
                }
                return;
            }
        }

        float targetDeleteFade = selectedMarkerIndices.isEmpty() ? 0.0f : 1.0f;
        if (deleteButtonFade < targetDeleteFade) {
            deleteButtonFade = Math.min(targetDeleteFade, deleteButtonFade + elapsedSec * 8.0f);
        } else if (deleteButtonFade > targetDeleteFade) {
            deleteButtonFade = Math.max(targetDeleteFade, deleteButtonFade - elapsedSec * 8.0f);
        }

        for (ToggleButton btn : toggleButtons) {
            btn.updateAnimation(elapsedSec);
        }

        nameField.update(elapsedSec);
        fieldX.update(elapsedSec);
        fieldY.update(elapsedSec);
        fieldZ.update(elapsedSec);

        float scale = Math.min((float) this.width / REF_W, (float) this.height / REF_H);
        float offsetX = (this.width - (REF_W * scale)) / 2.0f;
        float offsetY = (this.height - (REF_H * scale)) / 2.0f;
        double vMouseX = (mouseX - offsetX) / scale;
        double vMouseY = (mouseY - offsetY) / scale;

        context.getMatrices().push();
        context.getMatrices().translate(offsetX, offsetY, 0);
        context.getMatrices().scale(scale, scale, 1.0f);

        int academyX = REF_W - 766 - 3042;
        boolean hoveredAcademy = vMouseX >= academyX && vMouseX <= academyX + 766 && vMouseY >= 32 && vMouseY <= 32 + 52;
        int academyBorder = hoveredAcademy ? 0xFF3A3F4B : 0xFF1E2127;
        drawCustomButton(context, academyX, 32, 766, 75, academyBorder, 0xFF111316);
        drawCustomText(context, "Сделано учениками Kota Academy", REF_W - 3770, 54, 0xFFFFFFFF, 4.0f, false);

        drawCustomButton(context, REF_W - 850 - 1495, 780, 850, 321, 0xFF1E2127, 0xFF111316);
        int settingsX = REF_W - 2313;
        drawCustomText(context, "Настройки", settingsX, 812, 0xFFFFFFFF, 4.0f, false);
        drawCustomText(context, "Вкл/Выкл:", settingsX, 883, 0xFFC0C0C0, 4.0f, false);
        drawCustomText(context, "Автоматические метки:", settingsX, 954, 0xFFC0C0C0, 4.0f, false);
        drawCustomText(context, "Размер:", settingsX, 1025, 0xFFC0C0C0, 4.0f, false);

        int trackX = REF_W - 260 - 1532;
        int trackWidth = 260;
        int knobWidth = 52;
        int maxTravel = trackWidth - knobWidth;
        int trackY = 1006;

        drawCustomButton(context, trackX, trackY, trackWidth, 52, 0xFF1E2127, 0xFF111316);

        context.fill(REF_W - 1744, trackY + 34, REF_W - 1736, trackY + 18, 0xFF1E2127);
        context.fill(REF_W - 1744 + 52, trackY + 34, REF_W - 1736 + 52, trackY + 18, 0xFF1E2127);
        context.fill(REF_W - 1744 + 104, trackY + 34, REF_W - 1736 + 104, trackY + 18, 0xFF1E2127);
        context.fill(REF_W - 1744 + 156, trackY + 34, REF_W - 1736 + 156, trackY + 18, 0xFF1E2127);

        float progress = (ArmEventClient.config.markerScale - MIN_SCALE) / (MAX_SCALE - MIN_SCALE);
        progress = net.minecraft.util.math.MathHelper.clamp(progress, 0.0f, 1.0f);
        int knobX = trackX + (int) (progress * maxTravel);

        drawCustomButton(context, knobX, trackY, knobWidth, 52, 0xFF1E2127, 0xFF111316);

        String scaleText = String.format(java.util.Locale.ROOT, "%.1fx", ArmEventClient.config.markerScale);
        int textWidth = this.textRenderer.getWidth(scaleText) * 2;
        int knobTextX = knobX + (knobWidth - textWidth) / 2;
        drawCustomText(context, scaleText, knobTextX, trackY + 16, 0xFFFFFFFF, 2.0f, false);

        drawCustomButton(context, REF_W - 850 - 1495, 1111, 850, 220, 0xFF1E2127, 0xFF111316);

        int nameBorder = lerpColor(0xFF1E2127, 0xFF00E3D2, nameField.focusProgress);
        int xBorder    = lerpColor(0xFF1E2127, 0xFF00E3D2, fieldX.focusProgress);
        int yBorder    = lerpColor(0xFF1E2127, 0xFF00E3D2, fieldY.focusProgress);
        int zBorder    = lerpColor(0xFF1E2127, 0xFF00E3D2, fieldZ.focusProgress);
        int fieldFill  = 0xFF0B0D0F;

        drawCustomButton(context, 1939, 1131, 380, 50, nameBorder, fieldFill);
        drawCustomButton(context, 1939, 1186, 110, 50, xBorder, fieldFill);
        drawCustomButton(context, 2074, 1186, 110, 50, yBorder, fieldFill);
        drawCustomButton(context, 2209, 1186, 110, 50, zBorder, fieldFill);

        if (isOpen) {
            drawCustomButton(context, REF_W - 367 - 1118 , 851, 367, 364, 0xFF1E2127, 0xFF111316);
        }

        int pickedColor = colorPicker.getCurrentColor();
        int dynamicBorderColor = getLighterColor(pickedColor, 0.35f);
        drawCustomButton(context, REF_W - 104 - 1521, 1241, 104, 52, dynamicBorderColor, pickedColor);

        drawCustomText(context, "Название:", settingsX, 1142, 0xFFC0C0C0, 4.0f, false);
        drawCustomText(context, "Координаты:", settingsX, 1197, 0xFFC0C0C0, 4.0f, false);
        drawCustomText(context, "Цвет:", settingsX, 1246, 0xFFC0C0C0, 4.0f, false);

        nameField.render(context, offsetX, offsetY, scale);
        fieldX.render(context, offsetX, offsetY, scale);
        fieldY.render(context, offsetX, offsetY, scale);
        fieldZ.render(context, offsetX, offsetY, scale);

        drawCustomButton(context, REF_W - 850 - 1495, 1351, 850, 80, 0xFF1E2127, 0xFF111316);
        drawCustomText(context, "Создать метку", REF_W - 2068, 1375, 0xFFFFFFFF, 4.0f, false);

        if (deleteButtonFade > 0.0f) {
            float combinedAlpha = fadeProgress * deleteButtonFade;
            int delBorder = modifyAlpha(0xFFE73D4B, combinedAlpha);
            int delFill = modifyAlpha(0xFFA91925, combinedAlpha);

            int cut = 8, thick = 4;
            int dx = REF_W - 850 - 1495, dy = 1446, dw = 850, dh = 80;
            context.fill(dx + cut, dy, dx + dw - cut, dy + dh, delBorder);
            context.fill(dx, dy + cut, dx + dw, dy + dh - cut, delBorder);
            context.fill(dx + cut + thick, dy + thick, dx + dw - (cut + thick), dy + dh - thick, delFill);
            context.fill(dx + thick, dy + cut + thick, dx + dw - thick, dy + dh - (cut + thick), delFill);

            drawCustomText(context, "Удалить", REF_W - 2005, 1470, modifyAlpha(0xFFFFFFFF, combinedAlpha), 4.0f, false);
        }

        int listBgX = REF_W - 450 - 2360;
        drawCustomButton(context, listBgX, 780, 450, 599, 0xFF1E2127, 0xFF111316);
        drawCustomText(context, "Метки", REF_W - 2773, 812, 0xFFFFFFFF, 4.0f, false);

        int boxY = 870;
        int boxH = 490;
        int itemHeight = 95;

        context.enableScissor(listBgX + 5, boxY, listBgX + 445, boxY + boxH);

        for (int i = 0; i < ArmEventClient.config.markers.size(); i++) {
            ArmEventClient.Marker marker = ArmEventClient.config.markers.get(i);
            int drawY = (int) (boxY + (i * itemHeight) - scrollOffset);

            if (drawY + itemHeight > boxY && drawY < boxY + boxH) {
                boolean isSelected = selectedMarkerIndices.contains(i);
                int bgColor = isSelected ? 0xFF07524D : 0xFF1E2127;
                int borderColor = isSelected ? 0xFF00E3D2 : marker.color;

                double mx = Double.parseDouble(marker.x);
                double my = Double.parseDouble(marker.y);
                double mz = Double.parseDouble(marker.z);

                double dx = mx - (client.player != null ? client.player.getX() : 0);
                double dy = my - (client.player != null ? client.player.getY() : 0);
                double dz = mz - (client.player != null ? client.player.getZ() : 0);
                double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);

                drawCustomButton(context, listBgX + 20, drawY, 410, 85, borderColor, bgColor);

                drawCustomText(context, marker.name, listBgX + 40, drawY + 15, 0xFFFFFFFF, 4.0f, false);

                String coords = "X: " + marker.x + " Y: " + marker.y + " Z: " + marker.z;
                drawCustomText(context, coords, listBgX + 40, drawY + 55, 0xFFC0C0C0, 3.0f, false);
            }
        }
        context.disableScissor();

        for (ToggleButton btn : toggleButtons) {
            btn.render(context);
        }

        if (isOpen) {
            colorPicker.render(context, mouseX, mouseY, fadeProgress);
        }

        context.getMatrices().pop();
    }

    private int getLighterColor(int rgb, float factor) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        r = Math.min(255, (int)(r + (255 - r) * factor));
        g = Math.min(255, (int)(g + (255 - g) * factor));
        b = Math.min(255, (int)(b + (255 - b) * factor));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (isOpen) return false;

        float scale = Math.min((float) this.width / REF_W, (float) this.height / REF_H);
        float offsetX = (this.width - (REF_W * scale)) / 2.0f;
        float offsetY = (this.height - (REF_H * scale)) / 2.0f;

        double vMouseX = (mouseX - offsetX) / scale;
        double vMouseY = (mouseY - offsetY) / scale;

        int listBgX = REF_W - 450 - 2360;
        int boxY = 870;
        int boxH = 490;

        if (vMouseX >= listBgX && vMouseX <= listBgX + 450 && vMouseY >= boxY && vMouseY <= boxY + boxH) {
            int itemHeight = 95;
            float maxScroll = Math.max(0, ArmEventClient.config.markers.size() * itemHeight - boxH);

            scrollOffset -= verticalAmount * 40.0f;
            if (scrollOffset < 0) scrollOffset = 0;
            if (scrollOffset > maxScroll) scrollOffset = maxScroll;
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float scale = Math.min((float) this.width / REF_W, (float) this.height / REF_H);
        float offsetX = (this.width - (REF_W * scale)) / 2.0f;
        float offsetY = (this.height - (REF_H * scale)) / 2.0f;

        double vMouseX = (mouseX - offsetX) / scale;
        double vMouseY = (mouseY - offsetY) / scale;

        if (button == 0) {
            boolean clickedAnyWidget = false;

            if (isOpen) {
                if (colorPicker.mouseClicked(vMouseX, vMouseY)) {
                    return true;
                }
                isOpen = false;
            }

            int academyX = REF_W - 850 - 2953;
            if (vMouseX >= academyX && vMouseX <= academyX + 850 && vMouseY >= 32 && vMouseY <= 32 + 75) {
                playClickSound();
                net.minecraft.util.Util.getOperatingSystem().open("https://t.me/kotaacademy");
                return true;
            }

            int trackX = REF_W - 260 - 1532;
            int trackY = 1006;
            if (vMouseX >= trackX && vMouseX <= trackX + 260 && vMouseY >= trackY && vMouseY <= trackY + 52) {
                this.draggingScaleSlider = true;
                float prg = (float) (vMouseX - trackX - 26) / (260 - 52);
                prg = net.minecraft.util.math.MathHelper.clamp(prg, 0.0f, 1.0f);
                ArmEventClient.config.markerScale = Math.round((MIN_SCALE + prg * (MAX_SCALE - MIN_SCALE)) * 10.0f) / 10.0f;
                playClickSound();
                return true;
            }

            boolean clickedName = nameField.checkClick(vMouseX, vMouseY);
            boolean clickedX = fieldX.checkClick(vMouseX, vMouseY);
            boolean clickedY = fieldY.checkClick(vMouseX, vMouseY);
            boolean clickedZ = fieldZ.checkClick(vMouseX, vMouseY);

            nameField.setFocused(clickedName);
            fieldX.setFocused(clickedX);
            fieldY.setFocused(clickedY);
            fieldZ.setFocused(clickedZ);

            if (clickedName || clickedX || clickedY || clickedZ) {
                playClickSound();
                return true;
            }

            if (vMouseX >= REF_W - 104 - 1521 && vMouseX <= REF_W - 1521 && vMouseY >= 1241 && vMouseY <= 1241 + 52) {
                playClickSound();
                isOpen = !isOpen;
                return true;
            }

            int createBtnX = REF_W - 850 - 1495;
            if (vMouseX >= createBtnX && vMouseX <= createBtnX + 850 && vMouseY >= 1351 && vMouseY <= 1351 + 80) {
                playClickSound();
                clickedAnyWidget = true;

                String finalName = nameField.getRealText().isEmpty() ? "Метка" : nameField.getText();
                String fx = fieldX.getRealText();
                String fy = fieldY.getRealText();
                String fz = fieldZ.getRealText();

                if (this.client != null && this.client.player != null) {
                    if (fx.isEmpty()) fx = String.valueOf((int) Math.floor(this.client.player.getX()));
                    if (fy.isEmpty()) fy = String.valueOf((int) Math.floor(this.client.player.getY()));
                    if (fz.isEmpty()) fz = String.valueOf((int) Math.floor(this.client.player.getZ()));
                } else {
                    if (fx.isEmpty()) fx = "0";
                    if (fy.isEmpty()) fy = "64";
                    if (fz.isEmpty()) fz = "0";
                }

                int markerColor = colorPicker.getCurrentColor();
                ArmEventClient.config.markers.add(new ArmEventClient.Marker(finalName, fx, fy, fz, markerColor));
                ArmEventClient.saveConfig();

                nameField.clear();
                fieldX.clear();
                fieldY.clear();
                fieldZ.clear();

                return true;
            }

            if (deleteButtonFade > 0.0f && vMouseX >= createBtnX && vMouseX <= createBtnX + 850 && vMouseY >= 1446 && vMouseY <= 1446 + 80) {
                clickedAnyWidget = true;
                if (!selectedMarkerIndices.isEmpty()) {
                    playClickSound();
                    selectedMarkerIndices.sort((a, b) -> Integer.compare(b, a));
                    for (int index : selectedMarkerIndices) {
                        if (index >= 0 && index < ArmEventClient.config.markers.size()) {
                            ArmEventClient.config.markers.remove(index);
                        }
                    }
                    selectedMarkerIndices.clear();

                    float maxScroll = Math.max(0, ArmEventClient.config.markers.size() * 95 - 490);
                    if (scrollOffset > maxScroll) scrollOffset = maxScroll;

                    ArmEventClient.saveConfig();
                }
                return true;
            }

            int listBgX = REF_W - 450 - 2360;
            int boxY = 870;
            int boxH = 490;
            if (vMouseX >= listBgX && vMouseX <= listBgX + 450 && vMouseY >= boxY && vMouseY <= boxY + boxH) {
                clickedAnyWidget = true;
                int clickY = (int) (vMouseY - boxY + scrollOffset);
                int index = clickY / 95;

                if (index >= 0 && index < ArmEventClient.config.markers.size()) {
                    isDraggingInList = true;
                    draggedIndices.clear();
                    draggedIndices.add(index);

                    boolean hasShift = Screen.hasShiftDown();
                    if (hasShift) {
                        if (selectedMarkerIndices.contains(index)) {
                            selectedMarkerIndices.remove(Integer.valueOf(index));
                        } else {
                            selectedMarkerIndices.add(index);
                        }
                    } else {
                        selectedMarkerIndices.clear();
                        selectedMarkerIndices.add(index);
                    }

                    playClickSound();
                    return true;
                }
            }

            for (ToggleButton btn : toggleButtons) {
                if (btn.checkClick(vMouseX, vMouseY)) {
                    clickedAnyWidget = true;
                    return true;
                }
            }

            if (!clickedAnyWidget) {
                if (!selectedMarkerIndices.isEmpty()) {
                    selectedMarkerIndices.clear();
                    playClickSound();
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        float scale = Math.min((float) this.width / REF_W, (float) this.height / REF_H);
        float offsetX = (this.width - (REF_W * scale)) / 2.0f;
        float offsetY = (this.height - (REF_H * scale)) / 2.0f;

        double vMouseX = (mouseX - offsetX) / scale;
        double vMouseY = (mouseY - offsetY) / scale;

        if (this.draggingScaleSlider) {
            int trackX = REF_W - 260 - 1532;
            float prg = (float) (vMouseX - trackX - 26) / (260 - 52);
            prg = net.minecraft.util.math.MathHelper.clamp(prg, 0.0f, 1.0f);
            ArmEventClient.config.markerScale = Math.round((MIN_SCALE + prg * (MAX_SCALE - MIN_SCALE)) * 10.0f) / 10.0f;
            return true;
        }

        if (isOpen) {
            if (colorPicker.mouseDragged(vMouseX, vMouseY)) {
                return true;
            }
        }

        if (button == 0 && isDraggingInList && Screen.hasShiftDown()) {
            int listBgX = REF_W - 450 - 2360;
            int boxY = 870;
            int boxH = 490;

            if (vMouseX >= listBgX && vMouseX <= listBgX + 450 && vMouseY >= boxY && vMouseY <= boxY + boxH) {
                int clickY = (int) (vMouseY - boxY + scrollOffset);
                int index = clickY / 95;

                if (index >= 0 && index < ArmEventClient.config.markers.size()) {
                    if (!draggedIndices.contains(index)) {
                        draggedIndices.add(index);

                        if (selectedMarkerIndices.contains(index)) {
                            selectedMarkerIndices.remove(Integer.valueOf(index));
                        } else {
                            selectedMarkerIndices.add(index);
                        }
                    }
                }
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            isDraggingInList = false;
            draggedIndices.clear();
            colorPicker.mouseReleased();

            if (draggingScaleSlider) {
                draggingScaleSlider = false;
                ArmEventClient.saveConfig();
                return true;
            }
            ArmEventClient.saveConfig();
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (nameField.charTyped(chr, modifiers)) return true;
        if (fieldX.charTyped(chr, modifiers)) return true;
        if (fieldY.charTyped(chr, modifiers)) return true;
        if (fieldZ.charTyped(chr, modifiers)) return true;
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (nameField.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (fieldX.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (fieldY.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (fieldZ.keyPressed(keyCode, scanCode, modifiers)) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public void drawCustomButton(DrawContext context, int x, int y, int width, int height, int borderColor, int fillColor) {
        borderColor = modifyAlpha(borderColor, fadeProgress);
        fillColor = modifyAlpha(fillColor, fadeProgress);

        int cut = 8;
        int thick = 4;
        context.fill(x + cut, y, x + width - cut, y + height, borderColor);
        context.fill(x, y + cut, x + width, y + height - cut, borderColor);
        int fillOffset = cut + thick;
        context.fill(x + fillOffset, y + thick, x + width - fillOffset, y + height - thick, fillColor);
        context.fill(x + thick, y + fillOffset, x + width - thick, y + height - fillOffset, fillColor);
    }

    public void drawCustomText(DrawContext context, String text, int x, int y, int color, float scale, boolean shadow) {
        color = modifyAlpha(color, fadeProgress);

        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0);
        context.getMatrices().scale(scale, scale, 1.0f);
        context.drawText(this.textRenderer, text, 0, 0, color, shadow);
        context.getMatrices().pop();
    }

    private int lerpColor(int startColor, int endColor, float fraction) {
        int startA = (startColor >> 24) & 0xFF;
        int startR = (startColor >> 16) & 0xFF;
        int startG = (startColor >> 8) & 0xFF;
        int startB = startColor & 0xFF;

        int endA = (endColor >> 24) & 0xFF;
        int endR = (endColor >> 16) & 0xFF;
        int endG = (endColor >> 8) & 0xFF;
        int endB = endColor & 0xFF;

        int r = (int) (startR + fraction * (endR - startR));
        int g = (int) (startG + fraction * (endG - startG));
        int b = (int) (startB + fraction * (endB - startB));
        int a = (int) (startA + fraction * (endA - startA));

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public void playClickSound() {
        if (this.client != null && this.client.player != null) {
            this.client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.master(
                    net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK, 1.0f));
        }
    }

    public class CustomInputField {
        private final int x, y, width, height;
        private final String placeholder;
        private final String prefix;
        private final boolean isNumeric;
        private String currentText = "";
        private boolean isFocused = false;
        public float focusProgress = 0.0f;

        public CustomInputField(int x, int y, int width, int height, String placeholder, String prefix, boolean isNumeric) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.placeholder = placeholder;
            this.prefix = prefix;
            this.isNumeric = isNumeric;
        }

        public boolean checkClick(double vMouseX, double vMouseY) {
            return vMouseX >= x && vMouseX <= x + width && vMouseY >= y && vMouseY <= y + height;
        }

        public void setFocused(boolean focused) {
            this.isFocused = focused;
        }

        public void clear() {
            this.currentText = "";
        }

        public String getRealText() {
            return currentText;
        }

        public void update(float elapsedSec) {
            float target = isFocused ? 1.0f : 0.0f;
            float speed = 8.0f;
            if (focusProgress < target) focusProgress = Math.min(target, focusProgress + elapsedSec * speed);
            else if (focusProgress > target) focusProgress = Math.max(target, focusProgress - elapsedSec * speed);
        }

        public String getText() {
            return currentText.isEmpty() ? placeholder : currentText;
        }

        public void render(DrawContext context, float offsetX, float offsetY, float scale) {
            int textXStart = x + 15;

            if (prefix != null && !prefix.isEmpty() && currentText.isEmpty()) {
                drawCustomText(context, prefix, textXStart, y + 14, 0xFF676767, 3.0f, false);
                textXStart += textRenderer.getWidth(prefix) * 3.0f;
            }

            int padding = 10;
            context.enableScissor(x + padding, y, x + width - padding, y + height);

            String renderText = currentText.isEmpty() ? placeholder : currentText;
            int textColor = currentText.isEmpty() ? 0xFF676767 : 0xFFFFFFFF;

            if (isFocused && (System.currentTimeMillis() / 500 % 2 == 0)) {
                renderText += "_";
            }

            float textWidth = textRenderer.getWidth(renderText) * 3.0f;
            float maxAvailableWidth = width - (padding * 2);

            int finalRenderX = textXStart;

            if (textWidth > maxAvailableWidth) {
                finalRenderX = (int) (x + width - padding - textWidth);
            }

            drawCustomText(context, renderText, finalRenderX, y + 14, textColor, 3.0f, false);

            context.disableScissor();
        }

        public boolean charTyped(char chr, int modifiers) {
            if (!isFocused) return false;

            if (isNumeric) {
                if (!Character.isDigit(chr) && chr != '-') {
                    return false;
                }
            }

            if (currentText.length() < 32) {
                currentText += chr;
                return true;
            }
            return false;
        }

        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (!isFocused) return false;
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!currentText.isEmpty()) {
                    currentText = currentText.substring(0, currentText.length() - 1);
                    return true;
                }
            }
            return false;
        }
    }

    public class ToggleButton {
        private final int y;
        private final java.util.function.Supplier<Boolean> getter;
        private final java.util.function.Consumer<Boolean> setter;
        private float progress = 0.0f;
        private static final int textYOffset = 10;

        public ToggleButton(int y, java.util.function.Supplier<Boolean> getter, java.util.function.Consumer<Boolean> setter) {
            this.y = y;
            this.getter = getter;
            this.setter = setter;
        }

        public void initProgress() {
            this.progress = getter.get() ? 1.0f : 0.0f;
        }

        public void updateAnimation(float elapsedSec) {
            float target = getter.get() ? 1.0f : 0.0f;
            float speed = 6.0f;
            if (progress < target) progress = Math.min(target, progress + elapsedSec * speed);
            else if (progress > target) progress = Math.max(target, progress - elapsedSec * speed);
        }

        public void render(DrawContext context) {
            int bgX = REF_W - 104 - 1527;
            int bgBorderColor = lerpColor(0xFF7E161F, 0xFF00746B, progress);
            int bgFillColor = lerpColor(0xFF3A1115, 0xFF07524D, progress);
            int knobBorderColor = lerpColor(0xFFE73D4B, 0xFF00E3D2, progress);
            int knobFillColor = lerpColor(0xFFA91925, 0xFF00B8AA, progress);

            int startKnobX = REF_W - 52 - 1579;
            int knobX = startKnobX + (int) (52 * progress);

            drawCustomButton(context, bgX, y, 104, 52, bgBorderColor, bgFillColor);
            drawCustomButton(context, knobX, y, 52, 52, knobBorderColor, knobFillColor);

            String symbol = progress > 0.5f ? "o" : "x";
            int textX = knobX + (progress > 0.5f ? 17 : 16);
            drawCustomText(context, symbol, textX, y + textYOffset, 0xFFFFFFFF, 4.0f, false);
        }

        public boolean checkClick(double vMouseX, double vMouseY) {
            int bgX = REF_W - 104 - 1527;
            if (vMouseX >= bgX && vMouseX <= bgX + 104 && vMouseY >= y && vMouseY <= y + 52) {
                setter.accept(!getter.get());
                playClickSound();
                return true;
            }
            return false;
        }
    }
}