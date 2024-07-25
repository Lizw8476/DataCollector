package com.streamsets.pipeline.stage.destination.lib;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class DelimitedQuoteModeValueChooser extends BaseEnumChooserValues {
   public DelimitedQuoteModeValueChooser() {
      super(DelimitedQuoteMode.class);
   }
}
