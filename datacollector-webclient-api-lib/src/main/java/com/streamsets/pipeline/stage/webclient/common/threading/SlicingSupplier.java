package com.streamsets.pipeline.stage.webclient.common.threading;

import java.util.function.Supplier;

public interface SlicingSupplier extends Supplier {
   void cut();
}
