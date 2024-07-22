package _ss_com.google.protobuf;

import java.util.Map;

public interface StructOrBuilder extends MessageOrBuilder {
   int getFieldsCount();

   boolean containsFields(String var1);

   /** @deprecated */
   @Deprecated
   Map getFields();

   Map getFieldsMap();

   Value getFieldsOrDefault(String var1, Value var2);

   Value getFieldsOrThrow(String var1);
}
