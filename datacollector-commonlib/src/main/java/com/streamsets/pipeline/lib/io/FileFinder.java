package com.streamsets.pipeline.lib.io;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

public abstract class FileFinder {
   public abstract Set find() throws IOException;

   public abstract boolean forget(Path var1);

   public abstract void close();
}
