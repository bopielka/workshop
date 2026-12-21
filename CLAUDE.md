# Instructions for AI agents

What the project is: [README.md](README.md). How to run and test it: [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).
Deploying it: [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md). Server accounts and SSH keys:
[docs/SERVER_ACCESS.md](docs/SERVER_ACCESS.md).

## Ponytail

Work in [ponytail](https://github.com/DietrichGebert/ponytail) mode: the smallest change that fully
solves the task, reusing what the codebase already has, with no abstractions, options or
dependencies nobody asked for. The plugin is declared in `.claude/settings.json` and turns the mode
on at the start of each session. If it isn't installed, follow its rules anyway. It never cuts the
project's own rules below: the mobile check is part of every frontend change, not an extra.

## Tests check workflows with business value

Tests of both the backend and the frontend check what people using the shop do and get, not
whether Java, TypeScript, Spring or Angular work.

- One test is one workflow: the administrator logs in and out, a listing goes from draft to
  published and visitors find it, a visitor cannot change anything. It fails when that scenario
  stops working for real people.
- No tests of single simple behaviours: one filter, one validator, a getter, "the component is
  created", one label rendered. Hundreds of those check nothing.
- Backend: the real database (`@SpringBootTest`, rolled back) over mocks; mock only what is not
  being tested.
- Extend an existing workflow test before writing a new one. A few tests that catch real breakage
  beat many that do not.

## Mobile browsers count as much as desktop

Every change to the frontend (`carshopFE/`) has to work and look right in mobile browsers too, not
only on a desktop screen. Many visitors open the listings on a phone.

- Check each changed view at phone width (about 390 × 844, touch) as well as on desktop: nothing may
  overflow sideways, wrap mid-word or mid-number, or be cut off.
- The layout (`app.html`) is a full-height frame on wider screens: the navbar and the footer are
  always on screen and only the content scrolls. On phones the whole page scrolls: the navbar stays
  on top (keep it compact, it takes space from every page) and the footer is at the end.
- Use ng-zorro's responsive grid (`nzXs`, `nzSm`, `nzMd`, …) and Tailwind's breakpoint variants
  (`max-sm:`, `max-md:`) rather than fixed widths. On phones, page actions under the title are
  centered (`layout/page-wrapper`).
- Touch has no hover: whatever a tooltip or hover shows must also be reachable without it (e.g. icon
  buttons keep an `aria-label`, and their meaning is clear from the icon and color).
- When a change looks different on phones, mention how it was checked there (e.g. screenshots at
  phone width).
