package com.streamsets.pipeline.lib.io;

import com.streamsets.pipeline.api.impl.Utils;

public class FileEvent {
   private final LiveFile file;
   private final Action action;

   FileEvent(LiveFile file, Action action) {
      this.file = (LiveFile)Utils.checkNotNull(file, "file");
      this.action = (Action)Utils.checkNotNull(action, "action");
   }

   public Action getAction() {
      return this.action;
   }

   public LiveFile getFile() {
      return this.file;
   }

   public String toString() {
      return Utils.format("MultiFileReader.Event[file='{}' action='{}'", new Object[]{this.file, this.action});
   }

   public int hashCode() {
      return this.file.hashCode() + this.action.hashCode();
   }

   public boolean equals(Object obj) {
      if (obj == null) {
         return false;
      } else if (!(obj instanceof FileEvent)) {
         return false;
      } else {
         FileEvent other = (FileEvent)obj;
         return this.file.equals(other.file) && this.action == other.action;
      }
   }

   public static enum Action {
      START,
      END,
      ERROR;

      // $FF: synthetic method
      private static Action[] $values() {
         return new Action[]{START, END, ERROR};
      }
   }
}
