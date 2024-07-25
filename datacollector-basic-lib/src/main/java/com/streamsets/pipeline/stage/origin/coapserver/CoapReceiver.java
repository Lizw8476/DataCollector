package com.streamsets.pipeline.stage.origin.coapserver;

import com.streamsets.pipeline.api.Stage;
import java.io.IOException;
import java.util.List;

public interface CoapReceiver {
   List init(Stage.Context var1);

   String getResourceName();

   boolean process(byte[] var1) throws IOException;
}
