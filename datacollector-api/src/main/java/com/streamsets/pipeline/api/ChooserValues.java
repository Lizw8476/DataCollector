package com.streamsets.pipeline.api;

import java.util.List;

public interface ChooserValues {
   String getResourceBundle();

   List getValues();

   List getLabels();
}
