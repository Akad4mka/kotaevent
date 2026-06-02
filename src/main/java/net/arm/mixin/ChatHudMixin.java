package net.arm.mixin;

import net.arm.client.util.ChatCoordsIntercepter;
import net.arm.client.util.FunTimeEventParser;
import net.arm.client.util.HolyWorldEventParser;
import net.arm.client.util.ReallyWorldEventParser;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.MessageIndicator;
import net.minecraft.network.message.MessageSignatureData;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatHud.class)
public class ChatHudMixin {

    @ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V", at = @At("HEAD"), argsOnly = true)
    private Text modifyChatMessage(Text message) {
        return ChatCoordsIntercepter.modifyMessage(message);
    }

    @Inject(method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V", at = @At("HEAD"))
    private void onAddMessage(Text message, @Nullable MessageSignatureData signatureData, @Nullable MessageIndicator indicator, CallbackInfo ci) {
        if (message != null) {
            String rawText = message.getString();
            FunTimeEventParser.handleChatMessage(rawText);
            HolyWorldEventParser.handleChatMessage(rawText);
            ReallyWorldEventParser.handleChatMessage(rawText);
        }
    }
}