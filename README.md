# react-native-floating-overlay

A floating overlay ball for Android, powered by an Expo Module. It draws over
other apps using `SYSTEM_ALERT_WINDOW`, and you configure its look and press
action from JavaScript.

## Install

```bash
npx expo install react-native-floating-overlay
npx expo prebuild
```

Requires a development build (it contains native code) and **Android**. It does
not work in Expo Go, and iOS has no "draw over other apps" capability.

The overlay permission is declared by the package. You still have to ask the
user to grant "Display over other apps" in system settings.

## Usage

```tsx
import Floating, { showBall, hideBall } from 'react-native-floating-overlay';

Floating.initialize();

// Any shape, color and style
showBall({
  shape: 'rounded', // 'circle' | 'square' | 'rounded' | 'pill'
  color: '#1570EF',
  size: 56,
  borderColor: '#FFFFFF',
  borderWidth: 2,
  opacity: 1,
  text: '★',
  textColor: '#FFFFFF',
  textSize: 20,
});

// Built-in actions
showBall({ shape: 'circle', color: '#F04438', action: { type: 'openApp', packageName: 'com.whatsapp' } });
showBall({ shape: 'circle', color: '#12B76A', action: { type: 'openUrl', url: 'https://expo.dev' } });

// Developer-defined JS
showBall({
  shape: 'circle',
  color: '#7A5AF8',
  action: {
    type: 'js',
    onPress: () => {
      console.log('ball pressed');
    },
  },
});

hideBall();
```

## Options

| Option | Type | Default | Description |
| --- | --- | --- | --- |
| `shape` | `circle \| square \| rounded \| pill` | `circle` | Ball shape |
| `color` | `string` | `#1570EF` | Background color |
| `size` | `number` | `56` | Diameter in dp |
| `borderColor` | `string` | `#FFFFFF` | Border color |
| `borderWidth` | `number` | `2` | Border width in dp |
| `cornerRadius` | `number` | shape default | Custom corner radius in dp |
| `opacity` | `number` | `1` | 0–1 |
| `text` | `string` | – | Label or emoji inside the ball |
| `textColor` / `textSize` | `string` / `number` | `#FFFFFF` / `16` | Text style |
| `action` | `FloatingAction` | `js` | What a tap does |

## Actions

- `{ type: 'openApp', packageName }` – launch another app.
- `{ type: 'openUrl', url }` – open a web page or a deep link.
- `{ type: 'js', onPress }` – run your own JavaScript. The handler runs while
  the app's JS runtime is alive.

## Known limitations

- Android only.
- A foreground service with a persistent notification keeps the overlay alive.
- `js` actions require the app process to be running. `openApp` / `openUrl`
  keep working without JS.
- Screenshots of other apps require Android's MediaProjection consent flow and
  are not part of this package yet. Use a `js` action to trigger your own flow
  for now.

## How it works

`FloatingModule` starts `FloatingService`, a foreground service that adds a
`TextView` to a `WindowManager` overlay window. Touches are handled natively:
dragging moves the window, a tap runs the configured action or emits an
`onPress` event with the registered handler id.
