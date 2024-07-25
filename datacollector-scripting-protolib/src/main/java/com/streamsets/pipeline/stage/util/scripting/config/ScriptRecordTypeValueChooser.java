package com.streamsets.pipeline.stage.util.scripting.config;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ScriptRecordTypeValueChooser extends BaseEnumChooserValues {
   public ScriptRecordTypeValueChooser() {
      super(ScriptRecordType.class);
   }
}
