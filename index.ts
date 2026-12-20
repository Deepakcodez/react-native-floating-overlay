import { requireOptionalNativeModule, type EventSubscription } from 'expo-modules-core';

type NativePressEvent = { actionId: string };

type NativeFloatingModule = {
  addBall(options: Record<string, unknown>): void;
  updateBall(options: Record<string, unknown>): void;
  removeBall(): void;
  isBallShowing(): boolean;
  canDrawOverlays(): boolean;
  requestOverlayPermission(): void;
  addListener(
    eventName: 'onPress',
    listener: (event: NativePressEvent) => void
  ): EventSubscription;
};

const NativeFloating = requireOptionalNativeModule<NativeFloatingModule>('Floating');

const pressHandlers = new Map<string, () => void>();
let pressSubscription: EventSubscription | null = null;
let nextHandlerId = 0;

export type FloatingShape = 'circle' | 'square' | 'rounded' | 'pill';

export type FloatingStyle = {
  /** Ball shape. Defaults to `circle`. */
  shape?: FloatingShape;
  /** Background color, any CSS color string. */
  color?: string;
  /** Diameter in dp. */
  size?: number;
  borderColor?: string;
  /** Border width in dp. */
  borderWidth?: number;
  /** Corner radius in dp (overrides the shape's default). */
  cornerRadius?: number;
  /** 0–1. */
  opacity?: number;
  /** Optional label/emoji inside the ball. */
  text?: string;
  textColor?: string;
  textSize?: number;
};

export type FloatingAction =
  | { type: 'js'; onPress: () => void }
  | { type: 'openUrl'; url: string }
  | { type: 'openApp'; packageName: string };

export type FloatingOptions = FloatingStyle & { action?: FloatingAction };

function serialize(options: FloatingOptions) {
  const { action, ...style } = options;
  const payload: Record<string, unknown> = { ...style };

  if (action?.type === 'js') {
    const actionId = `floating-${nextHandlerId++}`;
    pressHandlers.set(actionId, action.onPress);
    payload.actionType = 'js';
    payload.actionId = actionId;
  } else if (action?.type === 'openUrl') {
    payload.actionType = 'openUrl';
    payload.actionValue = action.url;
  } else if (action?.type === 'openApp') {
    payload.actionType = 'openApp';
    payload.actionValue = action.packageName;
  }

  return payload;
}

/**
 * Starts listening for ball presses. Called automatically by `showBall`, so
 * you only need it if you want to subscribe before showing anything.
 */
export function initialize() {
  if (!NativeFloating || pressSubscription) {
    return;
  }
  pressSubscription = NativeFloating.addListener('onPress', ({ actionId }) => {
    pressHandlers.get(actionId)?.();
  });
}

/** Shows the ball, or restyles it if it is already showing. */
export function showBall(options: FloatingOptions = {}) {
  initialize();
  NativeFloating?.addBall(serialize(options));
}

/** Restyles or reconfigures the visible ball. */
export function updateBall(options: FloatingOptions = {}) {
  initialize();
  NativeFloating?.updateBall(serialize(options));
}

export function hideBall() {
  NativeFloating?.removeBall();
}

export function isBallShowing() {
  return NativeFloating?.isBallShowing() ?? false;
}

/** Whether the user has granted "Display over other apps". */
export function canDrawOverlays() {
  return NativeFloating?.canDrawOverlays() ?? false;
}

/** Opens the system settings page where the user grants the overlay permission. */
export function requestOverlayPermission() {
  NativeFloating?.requestOverlayPermission();
}

export default {
  initialize,
  showBall,
  updateBall,
  hideBall,
  isBallShowing,
  canDrawOverlays,
  requestOverlayPermission,
};
