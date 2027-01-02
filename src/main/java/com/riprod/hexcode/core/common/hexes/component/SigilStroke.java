package com.riprod.hexcode.core.common.hexes.component;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

public class SigilStroke {

    private String shapeId;
    private float relativeSize;

    public SigilStroke() {
    }

    public SigilStroke(String shapeId, float relativeSize) {
        this.shapeId = shapeId;
        this.relativeSize = relativeSize;
    }

    public String getShapeId() {
        return shapeId;
    }

    public float getRelativeSize() {
        return relativeSize;
    }

    public SigilStroke copy() {
        return new SigilStroke(shapeId, relativeSize);
    }

    public static final BuilderCodec<SigilStroke> CODEC = BuilderCodec
            .builder(SigilStroke.class, SigilStroke::new)
            .append(new KeyedCodec<>("ShapeId", Codec.STRING),
                    (c, v) -> c.shapeId = v,
                    c -> c.shapeId)
            .add()
            .append(new KeyedCodec<>("Size", Codec.FLOAT),
                    (c, v) -> c.relativeSize = v,
                    c -> c.relativeSize)
            .add()
            .build();
}
