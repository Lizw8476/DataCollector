package com.streamsets.pipeline.lib.jdbc;

public final class PrecisionAndScale {
   public final int precision;
   public final int scale;

   public PrecisionAndScale(int precision, int scale) {
      this.precision = precision;
      this.scale = scale;
   }
}
