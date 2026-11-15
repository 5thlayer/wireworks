---
status: accepted
---

# The Boiler and the Steam Engine move steam through the fluid capability

FactoryWorks Core's Boiler and Steam Engine joined Pipeworks segments through a Pipeworks API, took
their numbers from a corpus the Pack extracted from Factorio's data, valued fuel from a table the Pack
generated, and drew the engine on Oritech's model. ADR-0127 and ADR-0128 give both machines to
Wireworks and let no Module require another but Groundworks.

## Decision

*Amended by #42: the Boiler's tanks hold 2,000 mB each, and Steam has a bucket. See the amendment below.*

**The two machines own their tanks and meet pipes only through `Capabilities.Fluid.BLOCK`.** The
Boiler keeps a 600 mB water tank and a 200 mB steam tank, the Engine a 200 mB steam tank, and a port
block hands out a face on the sides its port opens onto. Wireworks names no pipe mod. Two things the
segments gave for free are rebuilt by hand:

- The Boiler offers its steam to whatever stands against its steam port each tick, so a Boiler beside
  an Engine needs no pipe.
- The Boiler's water faces draw from and fill one tank, so water passes through the front row.
- The Engine's steam passes through. Its row runs along its local x (amended below: through its
  narrow ends), and a face at either end remembers which end it took steam in at (saved with the
  block). Each tick, after burning, the Engine offers what its tank holds to whatever stands against the other end, an Engine or a pipe.
  Engines in a row share the steam in the order it reaches them, each burning its rate before it
  passes the rest on, so a starved row feeds its first Engine fully. Steam put in at a side, from
  above, or with no side named only fills that Engine and is never passed on, so no pair of Engines
  hands steam back and forth. Core got this from Pipeworks' segment; here it needs only the fluid
  capability.

The Boiler's water faces accept extraction as well as insertion, so a pipe can draw water back out of
a Boiler; that is accepted.

**Harvest is by pickaxe.** The Boiler and the Engine are mineable with a pickaxe and drop nothing
without one, whichever block of the footprint is broken.

**Parts answer from a listener ahead of Groundworks'.** Groundworks forwards a part's lookup to its
origin with the side unchanged, so the origin cannot tell which port was reached. The Boiler's part
block registers its fluid faces at the highest priority, and the anchor opens onto nothing.

**Factorio's numbers are plain constants** (ADR-0115): 1.8 MW, 165 degrees, 15 degrees, steam's
0.2 kJ, 200-unit boxes, 0.5 steam per tick for 900 kW. `BoilerSpec` and `SteamEngineSpec` derive the
per-tick rates from them and refuse a rate that does not land on a whole millibucket.

**Fuel is vanilla's burn time at 2,500 J per tick by default**, which makes coal's 1,600 ticks
Factorio's 4 MJ. ADR-0127 has burners read vanilla burn time. The conversion is
`boiler.joules_per_burn_tick` in the server config, since no table of fuel values ships with the
Module.

## Consequences

- `GuardedResourceHandler`, which stops a pipe that names no slot from walking past a per-slot
  refusal, is libworks-runtime's `io.github._5thlayer.libworks.transfer.GuardedResourceHandler`, nested in the
  jar (5thlayer/libworks#8).
- The art is Core's, unmodified, with the Boiler on vanilla textures until its 3x2 model is drawn.

## Amended by #42, on the Boiler's buckets

The Boiler first kept Factorio's boxes, 600 mB of water across its three ports and 200 mB of steam.
Both are now 2,000 mB, so that a bucket can empty into the water tank or fill from the steam tank whole
in the Boiler's bucket slots. Its rate and its fuel are unchanged, and the Steam Engine keeps its
200 mB box.

Steam also gets a bucket, `wireworks:steam_bucket`, which reverses its having none: the Boiler's steam
slot fills an empty bucket from the steam tank, and its water slot empties a water bucket into the water
tank, each sending the bucket to the output slot. The bucket draws upside down, through NeoForge's
fluid container model with `flip_gas`, since Steam is lighter than air. Superheated Steam keeps no
bucket.

## Amended, on pipes that push nothing

A Pipeworks pipe draws an arm toward a fluid inventory but never inserts into it, so the machines pull
what they burn, as Craftworks' machines pull their ingredients. The Boiler draws water from whatever
stands against either end of its water row. The Steam Engine, like the Steam Turbine, draws steam each
tick from whatever stands against either end of its row, through its own face at that end, so the end
it took steam in at is remembered and the steam passes on out of the other as before. It leaves the end
it passes on to alone, so a pipe there is not drawn back from, and it leaves another machine's Port
alone, since a Boiler's or a Reactor's pushes its own steam and another Engine's gives none. Nothing
trades back and forth. The rule lives on the Port's face, not on a list of machines: whatever answers
with one of Wireworks' Port faces is never drawn from.

## Amended, on the row through the narrow ends

The Steam Engine's and the Steam Turbine's row runs along their width, local z, so steam comes in and
goes out at their narrow ends, as Factorio's engine takes its pipes at its short ends. It ran along local
x, through their broad faces, which a player lining them up end to end did not expect. Each end shows
the orange output ring the Boiler's steam port shows. Since the Boiler's steam port opens out of its
back, the Engine it feeds now stands turned across it. A way on saved off the new axis is dropped on load, and the
generator waits for steam to come in at an end again. A block of the footprint whose neighbour at the
exiting end is the generator's own passes nothing to it.

## Amended, on Boilers side by side

A Boiler's water Ports are a row, as a generator's steam Ports are: water that comes in at one end of
its front row goes on out of the other, so Boilers placed side by side share one pipe's water, as
Factorio's boilers pass water through. Each tick the Boiler pulls from the end the water does not go
out of, boils, and then offers what its water tank holds to whatever stands against the other end, so
a starved row feeds its first Boiler fully. The end the water came in at is saved with the block. Water
put in with no side named, as a Boiler's own bucket slot fills it, sets no way: a Boiler no water came
into at an end passes nothing on, and one that has a way passes on the tank, bucket water and all, as an
Engine does. The Boiler pushes into whatever stands at its exiting end, so a Reactor's water Port there
is fed; the Reactor's own four water Ports pass nothing on.
