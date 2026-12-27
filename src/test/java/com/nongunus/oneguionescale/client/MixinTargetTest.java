package com.nongunus.oneguionescale.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.nongunus.oneguionescale.client.mixin.HudMixin;
import com.nongunus.oneguionescale.client.mixin.PlayerTabOverlayMixin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.classfile.ClassFile;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeModel;
import java.lang.classfile.Label;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.LabelTarget;
import java.lang.classfile.instruction.LocalVariable;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MixinTargetTest {
	@Test
	void effectsWrapperForwardsOnlyTheGraphicsArgument() throws ReflectiveOperationException {
		Hud.class.getDeclaredMethod("extractEffects", GuiGraphicsExtractor.class);
		var handler = HudMixin.class.getDeclaredMethod("restoreEffectsTransform", GuiGraphicsExtractor.class,
				Operation.class);
		assertArrayEquals(new String[]{"extractEffects"}, handler.getAnnotation(WrapMethod.class).method());
		handler.setAccessible(true);
		var forwarded = new AtomicInteger();
		Operation<Void> original = arguments -> {
			assertArrayEquals(new Object[]{null}, arguments);
			forwarded.incrementAndGet();
			return null;
		};

		int saved = HudScale.STATUS_EFFECT.getValue();
		try {
			for (int scale : new int[]{HudScale.UNCHANGED, 2}) {
				HudScale.STATUS_EFFECT.setValue(scale);
				handler.invoke(new HudMixin() {}, null, original);
				assertEquals(1, forwarded.getAndSet(0));
			}
		} finally {
			HudScale.STATUS_EFFECT.setValue(saved);
		}
	}

	@Test
	void playerListScalingWrapsOnlyTheVisibleContents() throws ReflectiveOperationException, IOException {
		var handler = PlayerTabOverlayMixin.class.getDeclaredMethod("scalePlayerList", PlayerTabOverlay.class,
				GuiGraphicsExtractor.class, int.class, Scoreboard.class, Objective.class, Operation.class);
		var wrapper = handler.getAnnotation(WrapOperation.class);
		assertArrayEquals(new String[]{"extractRenderState"}, wrapper.method());
		var render = code(PlayerTabOverlay.class, "extractRenderState").elementList();
		var contents = calls(render, "extractContents");
		assertEquals(1, contents.size());
		var call = contents.getFirst();
		assertEquals("L" + call.owner().asInternalName() + ";extractContents" + call.type().stringValue(),
				wrapper.at()[0].target());
		assertTrue(render.indexOf(calls(render, "nextStratum").getFirst()) < render.indexOf(call));
	}

	@Test
	void playerListCapturesLiveLocalsAtBothMeasurementsAndEveryFill() throws IOException {
		var contents = code(PlayerTabOverlay.class, "extractContents").elementList();
		var widths = calls(contents, "width").stream()
				.filter(call -> call.type().equalsString("(Lnet/minecraft/network/chat/FormattedText;)I"))
				.toList();
		assertEquals(2, widths.size());
		for (var width : widths) {
			assertLive(contents, width, 11, "info", "Lnet/minecraft/client/multiplayer/PlayerInfo;");
			assertLive(contents, width, 4, "displayObjective", "Lnet/minecraft/world/scores/Objective;");
		}
		assertEquals(2, calls(contents, "split").size());
		var fills = calls(contents, "fill");
		assertEquals(4, fills.size());
		for (var fill : fills) {
			assertLive(contents, fill, 13, "showHead", "Z");
			assertLive(contents, fill, 14, "widthForScore", "I");
			assertLive(contents, fill, 15, "slotWidth", "I");
			assertLive(contents, fill, 16, "xxo", "I");
		}
	}

	@Test
	void scaledDrawsRestoreThePoseOnNormalAndExceptionalExits() throws IOException {
		assertPoseCleanup(code(HudMixin.class, "restoreEffectsTransform"));
		assertPoseCleanup(code(PlayerTabOverlayMixin.class, "scalePlayerList"));
		assertPoseCleanup(code(PlayerTabOverlayMixin.class, "restorePlayerListTransform"));
	}

	private static CodeModel code(Class<?> owner, String name) throws IOException {
		try (var stream = owner.getResourceAsStream(owner.getSimpleName() + ".class")) {
			return ClassFile.of().parse(stream.readAllBytes()).methods().stream()
					.filter(method -> method.methodName().equalsString(name))
					.findFirst().orElseThrow().code().orElseThrow();
		}
	}

	private static List<InvokeInstruction> calls(List<CodeElement> elements, String name) {
		return elements.stream().filter(InvokeInstruction.class::isInstance)
				.map(InvokeInstruction.class::cast)
				.filter(call -> call.name().equalsString(name)).toList();
	}

	private static void assertLive(List<CodeElement> elements, InvokeInstruction call, int slot, String name,
			String type) {
		int position = elements.indexOf(call);
		// A slot can have several scopes, including separate assignments in each branch.
		assertTrue(elements.stream().filter(LocalVariable.class::isInstance).map(LocalVariable.class::cast)
				.filter(local -> local.slot() == slot && local.name().equalsString(name))
				.filter(local -> local.type().equalsString(type))
				.anyMatch(local -> positionOf(elements, local.startScope()) < position
						&& position < positionOf(elements, local.endScope())), name);
	}

	private static int positionOf(List<CodeElement> elements, Label label) {
		var target = elements.stream().filter(LabelTarget.class::isInstance).map(LabelTarget.class::cast)
				.filter(entry -> entry.label() == label).findFirst().orElseThrow();
		return elements.indexOf(target);
	}

	private static void assertPoseCleanup(CodeModel code) {
		var elements = code.elementList();
		var cleanup = code.exceptionHandlers().getFirst();
		int draw = elements.indexOf(calls(elements, "call").getLast());
		int start = positionOf(elements, cleanup.tryStart());
		int end = positionOf(elements, cleanup.tryEnd());
		int handler = positionOf(elements, cleanup.handler());
		assertTrue(cleanup.catchType().isEmpty());
		assertTrue(start < draw && draw < end);
		var pops = calls(elements, "popMatrix");
		assertEquals(2, pops.size());
		int normalPop = elements.indexOf(pops.getFirst());
		assertTrue(end <= normalPop && normalPop < handler);
		assertTrue(handler < elements.indexOf(pops.getLast()));
	}
}
