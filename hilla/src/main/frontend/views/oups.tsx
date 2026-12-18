/** A view that fails, to show the error view (CrashView in the Flow application). */
export default function CrashView(): never {
  throw new Error('Expected: view used to showcase what happens when an exception is thrown');
}
