# game-table-polish — design (draft)

## Decisions from the board

- Decision: Egy asztalnál, élőben ("Később lehet majd a távoli is elsőre élő") — Matyi, 2026-12-05, project-board #31
- Decision: Csak működjön ("Elsőre csak működjön, majd foglalkozunk a kinézettel később. Viszont a technikai felépítés a kinézetre jónak kell lennie -> design system, molecules and good cuts along the design layers. The architecture needs to be solid for the first version, thats not negotiable.") — Matyi, 2026-12-05, project-board #35

## What this means for the plan

- v1 is for in-person play: phones are open on the table, so no vote history or remote-play features yet.
- Visual polish (role art, fonts, icon) is deferred, **but** v1 must ship a design-system structure: tokens → atoms → molecules → screens, so the later restyle touches the design layer only. Non-negotiable for v1.
