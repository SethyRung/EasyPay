---
version: alpha
name: EasyPay
description: Native Android wallet design system based on Home.
colors:
  primary: "#C8252C"
  primary-active: "#A51F25"
  primary-soft: "#F9E5E6"
  on-primary: "#FFFFFF"
  on-primary-muted: "#FFEEEE"
  canvas: "#ECECEC"
  panel: "#DEDEDE"
  surface: "#FFFFFF"
  ink: "#251D25"
  body: "#454345"
  muted: "#61545F"
  icon-ink: "#575558"
typography:
  pixel-title:
    fontFamily: Geist Pixel Circle
    fontSize: 22px
    fontWeight: 400
  pixel-amount:
    fontFamily: Geist Pixel Circle
    fontSize: 36px
    fontWeight: 400
  body:
    fontFamily: Geist
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24.8px
  action:
    fontFamily: Geist
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
  caption:
    fontFamily: Geist
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18.2px
rounded:
  control: 14px
  wallet: 17px
  tile: 18px
  card: 20px
  panel: 28px
spacing:
  compact: 4px
  gap: 12px
  gutter: 16px
  touch-target: 48px
components:
  screen:
    backgroundColor: "{colors.canvas}"
    textColor: "{colors.body}"
    typography: "{typography.body}"
    padding: "{spacing.gutter}"
  screen-title:
    backgroundColor: "{colors.canvas}"
    textColor: "{colors.ink}"
    typography: "{typography.pixel-title}"
  screen-caption:
    backgroundColor: "{colors.canvas}"
    textColor: "{colors.muted}"
    typography: "{typography.caption}"
  dashboard-panel:
    backgroundColor: "#F4F4F4"
    textColor: "{colors.ink}"
    rounded: "{rounded.panel}"
  wallet-amount:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    typography: "{typography.pixel-amount}"
    rounded: "{rounded.wallet}"
    padding: "{spacing.gutter}"
  wallet-caption:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary-muted}"
    typography: "{typography.caption}"
    padding: "{spacing.compact}"
  shortcut-tile:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.icon-ink}"
    typography: "{typography.action}"
    rounded: "{rounded.tile}"
    height: 82px
  details-card:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.body}"
    rounded: "{rounded.card}"
    padding: "{spacing.gutter}"
  intro-card:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.pixel-title}"
    rounded: "{rounded.card}"
    padding: "{spacing.gutter}"
  button-primary:
    backgroundColor: "{colors.primary}"
    textColor: "{colors.on-primary}"
    typography: "{typography.action}"
    rounded: "{rounded.control}"
    height: "{spacing.touch-target}"
  button-secondary:
    backgroundColor: "{colors.surface}"
    textColor: "{colors.ink}"
    typography: "{typography.action}"
    rounded: "{rounded.control}"
    height: "{spacing.touch-target}"
  button-primary-active:
    backgroundColor: "{colors.primary-active}"
    textColor: "{colors.on-primary}"
  promotion:
    backgroundColor: "#093577"
    textColor: "{colors.on-primary}"
    typography: "{typography.action}"
    rounded: "{rounded.card}"
---

# EasyPay design system

## Overview

Home sets the visual identity. A white canvas, a red balance card and dotted white shortcuts give the wallet its hierarchy. Carry that identity into the rest of the app through shared colors, type, shapes and Lucide icons. Keep each screen organized around its own task.

## Colors

Use wallet red for the balance, financial summaries and primary actions. Use charcoal for regular icons and ink for headings. Keep most cards white on the gray canvas. Use a red ring for the account avatar.

Use `#D3D3D3` for separators, `#E0DEE0` for the dot texture and `#858285` for control outlines. Preserve colors supplied by promotional imagery. Pair semantic green, amber or red with an icon or text label to communicate status.

## Typography

Use rounded Doto for the Home greeting, account name, balance and section headings. Use Geist Pixel
Circle for other screen headings, account names and large wallet amounts. Keep Geist for labels,
buttons, forms and paragraphs. Use Geist Mono for technical text where alignment matters. Render
amounts as text with the appropriate currency and retain readable labels when values are hidden.

## Layout

The YAML dimensions use `px` for format compatibility. Read them as `dp` on Android and use `sp` for
type. Keep a 16 dp gutter on wallet screens and 12 dp between Home tiles. Home contains a
three-column shortcut grid, a scrolling chip row and a separate promotions section. Center native
wallet content up to 520 dp wide. Keep the principal actions for sending, topping up and viewing a
receipt in a footer above the Android system inset. Let the preceding content scroll independently.
Use at least 48 dp of touch area for active controls.

## Elevation & Depth

Use flat surfaces, rounded clips and hairlines to define groups. Home's dashboard panel fades from white to very light gray with a 1 dp shadow. Apply the dot pattern to shortcut tiles, icon wells and introductory surfaces. Use smooth surfaces behind forms, dense details and transaction lists.

## Shapes

Use 14 dp corners on standard controls, 17 dp on amount cards, 18 dp on shortcut tiles and 20 dp on
details and introductory cards. Use the 28 dp radius for the lower corners of the Home panel. Crop
avatars to circles.

## Motion

Retain platform press feedback, existing route transitions, balance visibility changes, and transaction progress feedback. Keep placeholders without a navigation action inert.

## Voice & Content Strategy

Use direct labels such as “Send,” “Top up,” and “Confirm payment.” Describe empty, pending, and error states in plain language. Expose entity names, references and amounts as text.

## Components

- **Home** pins the toolbar as content scrolls. The greeting and name shrink and fade while the
  profile photo moves into the toolbar. The header snaps open or closed when released partway
  through the transition. The balance uses a pixel readout with a visibility toggle. The
  shortcut grid uses charcoal Lucide icons and an outline heart for Favorites. Mini Apps opens the
  app directory.
- **Amounts** on Home, Top up and checkout use the shared red card.
  Put order details above the checkout total. Send money uses a red Savings balance card, a
  recipient picker and an outlined amount field on white that opens Android’s decimal keyboard.
  Transfer confirmation uses a green check and a white receipt with the amount in red.
- **Navigation** starts with Home’s shortcuts and toolbar and returns through the page’s Lucide Back control or the Android back gesture. Page titles use Geist Pixel Circle. Shared buttons and fields use Geist labels and a visible focus state.
- **App Sidebar** combines profile and settings in a full-screen dialog over Home. The toolbar and
  portrait share a wallet-red gradient. The toolbar stays in place while the portrait and account ID
  scroll away. A light panel with rounded top corners holds white menu rows. My Profile and Extras
  open within the sidebar. Log out uses the same row design directly below Merchant Mode.
- **Onboarding** uses a dotted introduction panel. Sign-in and sign-up use smooth white form panels
  with the account switch below.
- **Notifications** slides up over dimmed Home. The light sheet has a drag handle, Material 3
  primary tabs with a sliding red pill on a white track, and white notification cards grouped by date.
  Tabs are My Alerts, Transactions, and Announcements. My Alerts opens by default. Unread cards
  have a red indicator. Empty tabs center a muted bell and a “No Notifications” message below the tabs.
- **Transaction Details** opens over the selected notification tab and uses the same sheet background,
  rounded corners, drag handle, and dimming. A photo or initials sit beside the signed amount. A
  dashed divider separates the summary from the receipt rows.
- **Calendar** uses an empty-state panel until transaction history is available.
- **Mini Apps** opens a native directory with a Glitch Store card. The toolbar and status bar follow
  the mini app’s page color and switch icon colors for contrast. Info opens a bottom sheet with
  store artwork, its address, and the bridge connection status. Closing the Store returns to the directory.

## Do's and Don'ts

- Keep all wallet controls, labels and amounts native. Use image assets for photos and promotional artwork.
- Keep navigation and payment behavior independent of the visual treatment.
- Reserve prominent color and the pixel face for the primary action or information on each screen.
