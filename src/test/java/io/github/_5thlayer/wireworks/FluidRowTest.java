// SPDX-FileCopyrightText: 2026 5thlayer
// SPDX-License-Identifier: MIT

package io.github._5thlayer.wireworks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A fluid crosses a row in at one end and out of the other, from one supply a tick. */
class FluidRowTest {

    private enum End {
        FRONT,
        BACK
    }

    @Test
    void beforeAnyFluidCameInAPullDrawsAtEitherEnd() {
        FluidRow<End> row = new FluidRow<>();
        FluidRow<End>.Pull pull = row.pull();

        assertNull(row.passOn());
        assertTrue(pull.drawsAt(End.FRONT));
        assertTrue(pull.drawsAt(End.BACK));
    }

    @Test
    void aPullLeavesAloneTheEndTheFluidGoesOutOf() {
        FluidRow<End> row = new FluidRow<>();
        row.passOnAt(End.FRONT);
        FluidRow<End>.Pull pull = row.pull();

        assertTrue(pull.drawsAt(End.BACK));
        assertFalse(pull.drawsAt(End.FRONT));
    }

    @Test
    void theFirstSupplyOfATickEndsItsPullAtBothEnds() {
        FluidRow<End> row = new FluidRow<>();
        FluidRow<End>.Pull pull = row.pull();

        row.passOnAt(End.FRONT);

        assertFalse(pull.drawsAt(End.BACK));
        assertFalse(pull.drawsAt(End.FRONT));
        assertTrue(row.pull().drawsAt(End.BACK));
    }

    @Test
    void fluidComingInTheWayItAlreadyGoesKeepsThePullGoing() {
        FluidRow<End> row = new FluidRow<>();
        row.passOnAt(End.FRONT);
        FluidRow<End>.Pull pull = row.pull();

        row.passOnAt(End.FRONT);

        assertTrue(pull.drawsAt(End.BACK));
    }

    @Test
    void fluidPushedInAtTheOtherEndTurnsTheWay() {
        FluidRow<End> row = new FluidRow<>();
        row.passOnAt(End.FRONT);

        row.passOnAt(End.BACK);

        assertEquals(End.BACK, row.passOn());
        assertTrue(row.pull().drawsAt(End.FRONT));
    }

    @Test
    void aLoadRestoresTheWay() {
        FluidRow<End> row = new FluidRow<>();

        row.passOnAt(End.BACK);

        assertEquals(End.BACK, row.passOn());
    }
}
