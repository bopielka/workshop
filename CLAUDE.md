# Instructions for AI agents

What the project is: [README.md](README.md). How to run, test and deploy it: [DEVELOPMENT.md](DEVELOPMENT.md).

## Ponytail

Work in [ponytail](https://github.com/DietrichGebert/ponytail) mode: the smallest change that fully
solves the task, reusing what the codebase already has, with no abstractions, options or
dependencies nobody asked for. The plugin is declared in `.claude/settings.json` and turns the mode
on at the start of each session. If it isn't installed, follow its rules anyway. It never cuts the
project's own rules below: the mobile check is part of every frontend change, not an extra.

## Mobile browsers count as much as desktop

Every change to the frontend (`carshopFE/`) has to work and look right in mobile browsers too, not
only on a desktop screen. Many visitors open the listings on a phone.

- Check each changed view at phone width (about 390 × 844, touch) as well as on desktop: nothing may
  overflow sideways, wrap mid-word or mid-number, or be cut off.
- The layout is a full-height frame (`app.html`, `h-dvh`): the navbar and the footer are always on
  screen and only the content scrolls. Keep both compact on phones, they take space from every page.
- Use ng-zorro's responsive grid (`nzXs`, `nzSm`, `nzMd`, …) and Tailwind's breakpoint variants
  (`max-sm:`, `max-md:`) rather than fixed widths. On phones, page actions under the title are
  centered (`layout/page-wrapper`).
- Touch has no hover: whatever a tooltip or hover shows must also be reachable without it (e.g. icon
  buttons keep an `aria-label`, and their meaning is clear from the icon and color).
- When a change looks different on phones, mention how it was checked there (e.g. screenshots at
  phone width).
