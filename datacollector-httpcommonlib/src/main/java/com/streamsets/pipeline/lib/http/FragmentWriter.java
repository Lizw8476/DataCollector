package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.Stage;
import java.io.IOException;
import java.util.List;

public interface FragmentWriter {
   List init(Stage.Context var1);

   void destroy();

   int getMaxFragmentSizeKB();

   void write(List var1) throws IOException;
}
