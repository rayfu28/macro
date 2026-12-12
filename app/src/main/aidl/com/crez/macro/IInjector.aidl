// language: AIDL, file: IInjector.aidl
// [crez]
package com.crez.macro;

interface IInjector {
    void destroy() = 16777114;
    boolean tap(float x, float y, int holdMs) = 1;
    boolean swipe(float x1, float y1, float x2, float y2, int durMs) = 2;
}
// [crez]
