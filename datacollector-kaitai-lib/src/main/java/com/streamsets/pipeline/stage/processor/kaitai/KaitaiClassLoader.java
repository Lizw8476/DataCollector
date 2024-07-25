package com.streamsets.pipeline.stage.processor.kaitai;

import java.net.URL;
import java.net.URLClassLoader;

public class KaitaiClassLoader extends URLClassLoader {
   public KaitaiClassLoader(URL[] urls, ClassLoader parentClassLoader) {
      super(urls, parentClassLoader);
   }
}
