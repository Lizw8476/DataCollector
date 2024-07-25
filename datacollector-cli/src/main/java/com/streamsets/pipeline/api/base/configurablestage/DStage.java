package com.streamsets.pipeline.api.base.configurablestage;

import com.streamsets.pipeline.api.Stage;
import java.util.List;

public abstract class DStage implements Stage {
   private Stage stage;

   public Stage getStage() {
      return this.stage;
   }

   abstract Stage createStage();

   public final List init(Stage.Info info, Stage.Context context) {
      if (this.stage == null) {
         this.stage = this.createStage();
      }

      return this.stage.init(info, context);
   }

   public final void destroy() {
      if (this.stage != null) {
         this.stage.destroy();
      }

   }
}
