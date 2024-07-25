package com.streamsets.pipeline.stage.webclient.common.description.feature;

import com.streamsets.pipeline.api.Stage;
import java.util.List;

public interface WebClientInitialization {
   List init(Stage.Context var1, WebClientConfiguration var2, List var3);

   default List init(Stage.Context context, WebClientConfiguration configuration, List issues, int index) {
      return issues;
   }
}
