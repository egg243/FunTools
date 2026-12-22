package dev.funstaff.tools.mixin;

import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChatComponent.class)
public interface ChatComponentAccessor {
	@Accessor("trimmedMessages")
	List<GuiMessage.Line> funstaff$lines();

	@Invoker("screenToChatX")
	double funstaff$toChatX(double x);

	@Invoker("screenToChatY")
	double funstaff$toChatY(double y);

	@Invoker("getMessageLineIndexAt")
	int funstaff$lineAt(double x, double y);
}
