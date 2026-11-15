// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.wireworks.gametest;

import java.util.List;
import java.util.function.Consumer;

import com.mojang.serialization.MapCodec;
import io.github._5thlayer.wireworks.Wireworks;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLConstructModEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Module's game tests, run by the {@code gameTestServer} Gradle run: the Minecraft-integration
 * seam, with a real player on a real server. Each test stands on the {@code gametest/platform}
 * structure, a stone floor, and sets up what it needs itself, so the setup is in the diff. The
 * floor is committed at 25x7x7: twenty-five wide, for seven Steam Turbines end to end against a
 * Reactor, which also holds a creative pole's 18x18 area, a small pole wired seven blocks east and a
 * consumer only that pole reaches, and seven tall, for a column of
 * {@code MAX_SEGMENTS} with a block above. The libworks plugin's {@code buildGametestStructures} refuses
 * to write its default over it. It lives in the {@code gametest} source set, which only the Module's own
 * runs load, and hooks itself in, so the {@code @Mod} class names no game-test code and nothing gates it
 * (libworks ADR 0011).
 */
@EventBusSubscriber(modid = Wireworks.MOD_ID)
public final class WireworksGameTests {

    private static final Identifier PLATFORM = id("gametest/platform");

    private static final DeferredRegister<MapCodec<? extends GameTestInstance>> TEST_TYPES =
            DeferredRegister.create(Registries.TEST_INSTANCE_TYPE, Wireworks.MOD_ID);

    static {
        TEST_TYPES.register("code", () -> CodeGameTest.CODEC);
    }

    private WireworksGameTests() {
    }

    @SubscribeEvent
    static void construct(FMLConstructModEvent event) {
        register(event.getContainer().getEventBus());
    }

    public static void register(IEventBus modBus) {
        TEST_TYPES.register(modBus);
        TestConsumer.register(modBus);
        PassiveFluid.register(modBus);
        PoleReplaceTests.statePackGroup();
        // Posted only when game tests are enabled, which a production game never is.
        modBus.addListener(WireworksGameTests::registerTests);
    }

    private static void registerTests(RegisterGameTestsEvent event) {
        // Registered rather than borrowed, since the event hands out no lookup for vanilla's.
        var environment = event.registerEnvironment(id("default"), new TestEnvironmentDefinition.AllOf(List.of()));
        var tests = new Registrar(event, environment);
        GalleryTests.register(tests);
        LoadTests.register(tests);
        PlaysAloneTests.register(tests);
        CreativeTabTests.register(tests);
        ConfigTests.register(tests);
        ElectricNetworkTests.register(tests);
        PoleWireTests.register(tests);
        TransmissionPoleTests.register(tests);
        TransformerTests.register(tests);
        PoleColumnCostTests.register(tests);
        WireGestureTests.register(tests);
        PolePlanTests.register(tests);
        PoleReplaceTests.register(tests);
        SolarPanelTests.register(tests);
        AccumulatorTests.register(tests);
        EnergyFootprintTests.register(tests);
        BoilerTests.register(tests);
        BoilerRowTests.register(tests);
        SteamEngineTests.register(tests);
        SteamTurbineTests.register(tests);
        ReactorTests.register(tests);
        EnergyBlockDataTests.register(tests);
        BioresinTests.register(tests);
        PlasticAndBatteryTests.register(tests);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Wireworks.MOD_ID, path);
    }

    /** What a test class is handed: a name, a tick budget and a body per test. */
    record Registrar(RegisterGameTestsEvent event, Holder<TestEnvironmentDefinition<?>> environment) {

        void test(String name, int maxTicks, Consumer<GameTestHelper> body) {
            var id = id(name);
            CodeGameTest.define(id, body);
            event.registerTest(id, new CodeGameTest(id, new TestData<>(environment, PLATFORM, maxTicks, 0, true, Rotation.NONE)));
        }

        /**
         * A test that runs alone. Tests of one environment run together, side by side, and a wire's
         * reach is not bounded by its test's structure. The test config keeps every reach shorter than
         * the gap between tests, so a Transformer cannot wire itself to a neighbouring test's poles; a
         * test that places one also gets an environment of its own, which is a batch of its own.
         * So does a test that turns a pack on, which reloads the server's data under its whole batch.
         */
        void isolated(String name, int maxTicks, Consumer<GameTestHelper> body) {
            var alone = event.registerEnvironment(id("alone/" + name), new TestEnvironmentDefinition.AllOf(List.of()));
            var id = id(name);
            CodeGameTest.define(id, body);
            event.registerTest(id, new CodeGameTest(id, new TestData<>(alone, PLATFORM, maxTicks, 0, true, Rotation.NONE)));
        }
    }
}
