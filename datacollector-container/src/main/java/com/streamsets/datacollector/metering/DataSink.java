package com.streamsets.datacollector.metering;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;

public class DataSink {
   private final Class type;
   protected LinkedList sink = new LinkedList();
   protected final Function preparer;

   public DataSink(Class type, Function preparer) {
      this.preparer = preparer;
      this.type = type;
      this.init();
   }

   public static DataSink getSimpleSink(Class type) {
      return new DataSink(type, UnaryOperator.identity());
   }

   protected void init() {
      this.seed(Collections.emptyList());
   }

   public synchronized DataSink seed(List data) {
      Preconditions.checkNotNull(this.sink);
      this.sink.clear();
      this.sink.addAll(data);
      return this;
   }

   public synchronized void add(Object data) {
      Preconditions.checkNotNull(data);
      this.sink.add(this.preparer.apply(data));
   }

   public synchronized DataSink addAll(List data) {
      Preconditions.checkNotNull(data);
      data.forEach(this::add);
      return this;
   }

   public synchronized DataSink scan(Consumer scanner) {
      Preconditions.checkNotNull(scanner);
      scanner.accept(new LinkedList(this.sink));
      return this;
   }

   public synchronized DataSink filter(Function filter) {
      Preconditions.checkNotNull(filter);
      List filtered = (List)filter.apply(new LinkedList(this.sink));
      this.sink = new LinkedList(filtered);
      return this;
   }

   public synchronized DataSink drain(Consumer drainer) {
      Preconditions.checkNotNull(drainer);
      drainer.accept(new LinkedList(this.sink));
      this.init();
      return this;
   }

   public synchronized Class getType() {
      return this.type;
   }

   @VisibleForTesting
   public synchronized List getSink() {
      return new LinkedList(this.sink);
   }
}
