package com.streamsets.pipeline.lib.offset;

import com.streamsets.pipeline.api.StageException;
import java.util.ArrayList;
import java.util.List;

public class OffsetDescriptor {
   private List fieldsDictionary = new ArrayList();
   private OffsetHandler handler;

   public List getFieldsDictionary() {
      return this.fieldsDictionary;
   }

   public void setFieldsDictionary(List fieldsDictionary) {
      this.fieldsDictionary = fieldsDictionary;
   }

   public OffsetHandler getHandler() {
      return this.handler;
   }

   public void setHandler(Class handler) {
      try {
         this.handler = (OffsetHandler)handler.newInstance();
      } catch (InstantiationException var3) {
         throw new StageException(OffsetError.OFFSET_021, new Object[]{handler.getName(), var3});
      } catch (IllegalAccessException var4) {
         throw new StageException(OffsetError.OFFSET_022, new Object[]{handler.getName(), var4});
      }
   }
}
