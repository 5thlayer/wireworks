// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.wireworks.gametest;

import io.github._5thlayer.wireworks.BoilerBlockEntity;
import io.github._5thlayer.wireworks.BoilerSlots;
import io.github._5thlayer.wireworks.WireworksRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Boilers side by side pass water along their front row, as Steam Engines end to end pass steam: water
 * that comes in at one end of a Boiler's water row goes on out of the other, into the Boiler beside it.
 *
 * <p>The Boilers face north, so each front row runs along x and its water Ports open west and east.
 * Each is three wide, so the anchors stand three apart and one's east end touches the next one's west.
 */
final class BoilerRowTests {

    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos[] ROW = {new BlockPos(4, 1, 1), new BlockPos(7, 1, 1), new BlockPos(10, 1, 1)};

    /** The parts' numbers at the front row's two ends. */
    private static final int WEST_END = 1;
    private static final int EAST_END = 2;

    /** Too big for a row of Boilers' 2,000 mB tanks to empty within a test. */
    private static final int BIG_PIPE = 100_000;

    private BoilerRowTests() {
    }

    static void register(WireworksGameTests.Registrar tests) {
        tests.test("boiler_row_passes_water_on_to_the_boiler_beside_it", 40, BoilerRowTests::passesWaterOn);
        tests.test("boiler_row_passes_water_from_the_east_end_westward", 40, BoilerRowTests::passesWaterWestward);
        tests.test("boiler_row_of_three_fed_at_one_end_all_boil", 100, BoilerRowTests::allBoil);
        tests.test("boiler_row_draws_nothing_back_from_the_end_it_passes_to", 80, BoilerRowTests::drawsNothingBack);
        tests.test("boiler_row_passes_on_nothing_put_in_with_no_side", 40, BoilerRowTests::passesNothingFromNoSide);
        tests.test("boiler_row_remembers_the_way_across_a_reload", 20, BoilerRowTests::remembersTheWay);
    }

    private static void placeRow(GameTestHelper helper) {
        for (BlockPos anchor : ROW) {
            Network.footprint(helper, WireworksRegistries.BOILER_FOOTPRINT, anchor, FACING);
        }
    }

    private static BoilerBlockEntity boilerAt(GameTestHelper helper, BlockPos anchor) {
        return helper.getBlockEntity(anchor, BoilerBlockEntity.class);
    }

    /** The block against the water row end {@code end} of the Boiler at {@code anchor}. */
    private static BlockPos against(BlockPos anchor, Direction end) {
        return end == Direction.WEST ? anchor.west(2) : anchor.east(2);
    }

    private static BlockPos part(GameTestHelper helper, BlockPos anchor, int number) {
        return WireworksRegistries.BOILER_FOOTPRINT.positions(helper.absolutePos(anchor), FACING).get(number);
    }

    private static FluidResource water() {
        return FluidResource.of(Fluids.WATER);
    }

    private static int insert(GameTestHelper helper, BlockPos pos, Direction side, int amount) {
        ResourceHandler<FluidResource> face = helper.getLevel().getCapability(Capabilities.Fluid.BLOCK, pos, side);
        try (Transaction transaction = Transaction.openRoot()) {
            int taken = face.insert(water(), amount, transaction);
            transaction.commit();
            return taken;
        }
    }

    /** Water a pipe at the west end stands in reaches every Boiler of the row, with no fuel to boil it. */
    private static void passesWaterOn(GameTestHelper helper) {
        placeRow(helper);
        PassiveFluid.stand(helper, against(ROW[0], Direction.WEST), water(), 1_000, PassiveFluid.PIPE_CAPACITY);
        helper.runAfterDelay(20, () -> {
            int held = 0;
            for (BlockPos anchor : ROW) {
                held += boilerAt(helper, anchor).water();
            }
            if (held != 1_000) {
                helper.fail("the row holds " + held + " mB of the pipe's 1000", ROW[0]);
            }
            if (boilerAt(helper, ROW[2]).water() <= 0) {
                helper.fail("no water reached the last Boiler of the row", ROW[2]);
            }
            helper.succeed();
        });
    }

    /** Which end the water comes in at decides which way it passes. */
    private static void passesWaterWestward(GameTestHelper helper) {
        placeRow(helper);
        PassiveFluid.stand(helper, against(ROW[2], Direction.EAST), water(), 1_000, PassiveFluid.PIPE_CAPACITY);
        helper.runAfterDelay(20, () -> {
            if (boilerAt(helper, ROW[0]).water() <= 0) {
                helper.fail("water pulled in at the east end did not reach the west Boiler", ROW[0]);
            }
            helper.succeed();
        });
    }

    /** Each Boiler boils its rate before it passes the rest on, so a well-fed row boils all along. */
    private static void allBoil(GameTestHelper helper) {
        placeRow(helper);
        PassiveFluid.stand(helper, against(ROW[0], Direction.WEST), water(), BIG_PIPE, BIG_PIPE);
        for (BlockPos anchor : ROW) {
            boilerAt(helper, anchor).setItem(BoilerSlots.FUEL, new ItemStack(Items.COAL, 4));
        }
        helper.runAfterDelay(60, () -> {
            for (BlockPos anchor : ROW) {
                if (boilerAt(helper, anchor).steam() <= 0) {
                    helper.fail("a Boiler of the row fed at its west end made no steam", anchor);
                }
            }
            helper.succeed();
        });
    }

    /** A pipe at each end: water pulled in at the west goes out of the east, and the far pipe only fills. */
    private static void drawsNothingBack(GameTestHelper helper) {
        placeRow(helper);
        BlockPos in = against(ROW[0], Direction.WEST);
        BlockPos out = against(ROW[2], Direction.EAST);
        PassiveFluid.stand(helper, in, water(), BIG_PIPE, BIG_PIPE);
        PassiveFluid.stand(helper, out, water(), 0, BIG_PIPE);
        int[] earlier = {0};
        helper.runAfterDelay(30, () -> earlier[0] = PassiveFluid.amount(helper, out));
        helper.runAfterDelay(50, () -> {
            int later = PassiveFluid.amount(helper, out);
            if (earlier[0] <= 0 || later <= earlier[0]) {
                helper.fail("the far pipe held " + earlier[0] + " mB then " + later + " mB: water did not keep passing on", ROW[2]);
            }
            helper.succeed();
        });
    }

    /** Water put in with no side named, as a bucket in its slot puts it, turns no way on, so a Boiler none came into passes it nowhere. */
    private static void passesNothingFromNoSide(GameTestHelper helper) {
        placeRow(helper);
        insert(helper, part(helper, ROW[1], WEST_END), null, 1_000);
        helper.runAfterDelay(20, () -> {
            for (int i : new int[] {0, 2}) {
                int held = boilerAt(helper, ROW[i]).water();
                if (held != 0) {
                    helper.fail("the Boiler beside the filled one holds " + held + " mB that no row end gave", ROW[i]);
                }
            }
            helper.succeed();
        });
    }

    /** The end the water goes on out of is saved with the Boiler and comes back on a reload. */
    private static void remembersTheWay(GameTestHelper helper) {
        placeRow(helper);
        insert(helper, part(helper, ROW[0], WEST_END), Direction.WEST, 10);
        BoilerBlockEntity boiler = boilerAt(helper, ROW[0]);
        CompoundTag saved = boiler.saveWithFullMetadata(helper.getLevel().registryAccess());
        if (!"east".equals(saved.getStringOr("WaterPassOn", ""))) {
            helper.fail("water that came in at the west end is saved as passing "
                    + saved.getStringOr("WaterPassOn", "nowhere"), ROW[0]);
            return;
        }
        BlockEntity loaded = BlockEntity.loadStatic(boiler.getBlockPos(), boiler.getBlockState(), saved,
                helper.getLevel().registryAccess());
        if (!(loaded instanceof BoilerBlockEntity reloaded)
                || !"east".equals(reloaded.saveWithFullMetadata(helper.getLevel().registryAccess())
                        .getStringOr("WaterPassOn", ""))) {
            helper.fail("the Boiler did not keep the way its water passes across a reload", ROW[0]);
            return;
        }
        helper.succeed();
    }
}
