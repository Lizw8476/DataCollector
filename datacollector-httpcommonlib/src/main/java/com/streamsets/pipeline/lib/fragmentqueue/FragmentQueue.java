package com.streamsets.pipeline.lib.fragmentqueue;

import com.streamsets.pipeline.lib.http.FragmentWriter;
import java.io.IOException;
import java.util.List;

public interface FragmentQueue extends FragmentWriter {
   int getLostFragmentsCountAndReset();

   List poll(int var1) throws IOException;

   List poll(int var1, long var2) throws IOException, InterruptedException;
}
