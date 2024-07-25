package com.streamsets.pipeline.api.impl;

import com.streamsets.pipeline.api.ErrorCode;

public class TypeSupportConversionException extends IllegalArgumentException {
   public final ErrorCode errorCode;
   public final Object[] params;

   public TypeSupportConversionException(ErrorCode errorCode, Object... params) {
      super(Utils.format(errorCode.getMessage(), params));
      this.errorCode = errorCode;
      this.params = params;
   }
}
