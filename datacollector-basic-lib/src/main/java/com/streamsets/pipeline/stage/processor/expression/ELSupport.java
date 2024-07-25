package com.streamsets.pipeline.stage.processor.expression;

import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ELSupport {
   private ELSupport() {
   }

   @ElFunction(
      prefix = "",
      name = "emptyMap",
      description = "Creates an empty map"
   )
   public static Map createEmptyMap() {
      return new HashMap();
   }

   @ElFunction(
      prefix = "",
      name = "size",
      description = "Returns the size of a map"
   )
   public static int size(@ElParam("map") Map map) {
      return map != null ? map.size() : -1;
   }

   @ElFunction(
      prefix = "",
      name = "isEmptyMap",
      description = "Returns true if a map is empty"
   )
   public static boolean isEmptyMap(@ElParam("map") Map map) {
      return map == null || map.isEmpty();
   }

   @ElFunction(
      prefix = "",
      name = "emptyList",
      description = "Creates an empty list"
   )
   public static List createEmptyList() {
      return new ArrayList();
   }

   @ElFunction(
      prefix = "",
      name = "length",
      description = "Returns the length of a list"
   )
   public static int length(@ElParam("list") List list) {
      return list != null ? list.size() : -1;
   }

   @ElFunction(
      prefix = "",
      name = "isEmptyList",
      description = "Returns true if a list is empty"
   )
   public static boolean isEmptyList(@ElParam("list") List list) {
      return list == null || list.isEmpty();
   }
}
