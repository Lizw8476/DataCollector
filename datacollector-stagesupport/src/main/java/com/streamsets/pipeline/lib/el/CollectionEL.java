package com.streamsets.pipeline.lib.el;

import com.streamsets.pipeline.api.ElFunction;
import com.streamsets.pipeline.api.ElParam;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class CollectionEL {
   @ElFunction(
      prefix = "collection",
      name = "contains",
      description = "Returns true if given collection contains given item."
   )
   public static boolean contains(@ElParam("collection") Collection collection, @ElParam("item") Object item) {
      return collection == null ? false : collection.contains(item);
   }

   @ElFunction(
      prefix = "collection",
      name = "filterByRegExp",
      description = "Filter given collection by regular expression (will cast each object to string for the mapping)."
   )
   public static List filterByRegExp(@ElParam("collection") Collection collection, @ElParam("regexp") String regexp) {
      if (collection != null && regexp != null) {
         Pattern pattern = Pattern.compile(regexp);
         return (List)collection.stream().filter((i) -> {
            return pattern.matcher(i.toString()).find();
         }).collect(Collectors.toList());
      } else {
         return Collections.emptyList();
      }
   }

   @ElFunction(
      prefix = "collection",
      name = "size",
      description = "Return size of the collection."
   )
   public static int size(@ElParam("collection") Collection collection) {
      return collection == null ? 0 : collection.size();
   }

   @ElFunction(
      prefix = "collection",
      name = "get",
      description = "Return given index from the collection."
   )
   public static Object get(@ElParam("collection") Collection collection, @ElParam("index") int index) {
      if (collection == null) {
         return null;
      } else {
         Iterator it = collection.iterator();

         Object last;
         for(last = null; index >= 0 && it.hasNext(); --index) {
            last = it.next();
         }

         return index == -1 ? last : null;
      }
   }
}
