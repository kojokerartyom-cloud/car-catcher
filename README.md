# Car catcher

A phone web app for spotting and collecting real cars. Aim the live camera at a car, take a photo, and Claude identifies the make, model, year, category and rarity. Catches go into your garage and earn coins.

- Open the site on your phone and allow camera access.
- Add your own Anthropic API key in Profile. It is stored only on that phone.
- Catches and photos are saved on the phone (IndexedDB). Number plates and faces are pixelated before saving; only a hash of the plate is kept.

Everything is in `index.html`; no build step.
