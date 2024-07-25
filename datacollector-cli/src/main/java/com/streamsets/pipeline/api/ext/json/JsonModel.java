package com.streamsets.pipeline.api.ext.json;

import java.io.IOException;
import java.util.Map;

public interface JsonModel {
   String getKeyTextValue(String var1);

   Object readValue(Class var1) throws IOException;

   Object readValue(Class var1, Map var2) throws IOException;

   Object readValue(Class var1, Object var2) throws IOException;

   Object readValue(Class var1, Object var2, Map var3) throws IOException;
}
