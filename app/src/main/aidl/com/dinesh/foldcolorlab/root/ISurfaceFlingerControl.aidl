package com.dinesh.foldcolorlab.root;

interface ISurfaceFlingerControl {
    boolean applyColorMatrix(in float[] matrix, int modeOrdinal);
    boolean clearColorMatrix();
    int getUid();
}
