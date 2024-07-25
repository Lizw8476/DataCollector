package com.streamsets.pipeline.spark;

import com.streamsets.pipeline.BootstrapCluster;
import com.streamsets.pipeline.ClusterFunctionProvider;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.impl.Pair;
import com.streamsets.pipeline.spark.api.SparkTransformer;
import com.streamsets.pipeline.spark.api.TransformResult;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.spark.rdd.RDD;
import org.apache.spark.streaming.dstream.DStream;
import scala.Function1;
import scala.Serializable;
import scala.Tuple2;
import scala.collection.Iterator;
import scala.collection.TraversableOnce;
import scala.collection.mutable.ArrayBuffer;
import scala.collection.mutable.Queue;
import scala.math.Ordering;
import scala.reflect.ClassTag;
import scala.reflect.ClassTag.;
import scala.runtime.BoxedUnit;
import scala.runtime.BoxesRunTime;
import scala.runtime.IntRef;
import scala.runtime.ObjectRef;

public final class Driver$ {
   public static final Driver$ MODULE$;
   private final ArrayBuffer transformers;
   private Queue previousIncomingData;
   private Queue com$streamsets$pipeline$spark$Driver$$previousGeneratedRDDs;
   private boolean initialized;
   private final String com$streamsets$pipeline$spark$Driver$$ERROR_HEADER;
   private KafkaOffsetManager com$streamsets$pipeline$spark$Driver$$offsetManager;
   private int partitionCount;

   static {
      new Driver$();
   }

   public ArrayBuffer transformers() {
      return this.transformers;
   }

   private Queue previousIncomingData() {
      return this.previousIncomingData;
   }

   private void previousIncomingData_$eq(Queue x$1) {
      this.previousIncomingData = x$1;
   }

   public Queue com$streamsets$pipeline$spark$Driver$$previousGeneratedRDDs() {
      return this.com$streamsets$pipeline$spark$Driver$$previousGeneratedRDDs;
   }

   private void com$streamsets$pipeline$spark$Driver$$previousGeneratedRDDs_$eq(Queue x$1) {
      this.com$streamsets$pipeline$spark$Driver$$previousGeneratedRDDs = x$1;
   }

   private boolean initialized() {
      return this.initialized;
   }

   private void initialized_$eq(boolean x$1) {
      this.initialized = x$1;
   }

   public String com$streamsets$pipeline$spark$Driver$$ERROR_HEADER() {
      return this.com$streamsets$pipeline$spark$Driver$$ERROR_HEADER;
   }

   public KafkaOffsetManager com$streamsets$pipeline$spark$Driver$$offsetManager() {
      return this.com$streamsets$pipeline$spark$Driver$$offsetManager;
   }

   private void com$streamsets$pipeline$spark$Driver$$offsetManager_$eq(KafkaOffsetManager x$1) {
      this.com$streamsets$pipeline$spark$Driver$$offsetManager = x$1;
   }

   private int partitionCount() {
      return this.partitionCount;
   }

   private void partitionCount_$eq(int x$1) {
      this.partitionCount = x$1;
   }

   public void foreach(DStream dstream, KafkaOffsetManager kafkaOffsetManager) {
      this.com$streamsets$pipeline$spark$Driver$$offsetManager_$eq(kafkaOffsetManager);
      dstream.foreachRDD(new Serializable() {
         public static final long serialVersionUID = 0L;

         public final void apply(RDD rdd) {
            Driver$.MODULE$.process(rdd.map(new Serializable(this) {
               public static final long serialVersionUID = 0L;

               public final Tuple2 apply(ConsumerRecord c) {
                  return new Tuple2(c.key(), c.value());
               }
            }, .MODULE$.apply(Tuple2.class)));
            Driver$.MODULE$.com$streamsets$pipeline$spark$Driver$$offsetManager().saveOffsets(rdd);
         }
      });
   }

   public void foreachTuple(DStream dstream, KafkaOffsetManager kafkaOffsetManager) {
      this.com$streamsets$pipeline$spark$Driver$$offsetManager_$eq(kafkaOffsetManager);
      dstream.foreachRDD(new Serializable() {
         public static final long serialVersionUID = 0L;

         public final void apply(RDD rdd) {
            Driver$.MODULE$.process(rdd);
            Driver$.MODULE$.com$streamsets$pipeline$spark$Driver$$offsetManager().saveOffsets(rdd);
         }
      });
   }

   public void process(RDD rdd) {
      synchronized(this) {
         this.previousIncomingData().foreach(new Serializable() {
            public static final long serialVersionUID = 0L;

            public final RDD apply(RDD x$1) {
               return x$1.unpersist(false);
            }
         });
         this.previousIncomingData().clear();
         this.com$streamsets$pipeline$spark$Driver$$previousGeneratedRDDs().foreach(new Serializable() {
            public static final long serialVersionUID = 0L;

            public final RDD apply(RDD x$2) {
               return x$2.unpersist(false);
            }
         });
         this.com$streamsets$pipeline$spark$Driver$$previousGeneratedRDDs().clear();
         this.previousIncomingData().$plus$eq(rdd);
         if (this.transformers().isEmpty()) {
            this.transformers().$plus$plus$eq((TraversableOnce)scala.collection.JavaConverters..MODULE$.asScalaBufferConverter(BootstrapCluster.getTransformers()).asScala());
         } else {
            BoxedUnit var10000 = BoxedUnit.UNIT;
         }

         if (this.partitionCount() == -1) {
            if (((String[])scala.Predef..MODULE$.refArrayOps((Object[])scala.Predef..MODULE$.refArrayOps((Object[])rdd.sparkContext().getClass().getMethods()).map(new Serializable() {
               public static final long serialVersionUID = 0L;

               public final String apply(Method x$3) {
                  return x$3.getName();
               }
            }, scala.Array..MODULE$.canBuildFrom(.MODULE$.apply(String.class)))).filter(new Serializable() {
               public static final long serialVersionUID = 0L;

               public final boolean apply(String x$4) {
                  return x$4.matches("getExecutorStorageStatus");
               }
            })).length > 0) {
               this.partitionCount_$eq(rdd.sparkContext().getExecutorStorageStatus().length - 1);
            } else {
               this.partitionCount_$eq(rdd.sparkContext().statusTracker().getExecutorInfos().length);
            }
         }

         RDD incoming = this.transformers().nonEmpty() ? this.com$streamsets$pipeline$spark$Driver$$repartition$1(rdd, .MODULE$.apply(Tuple2.class)) : rdd;
         this.previousIncomingData().$plus$eq(incoming);
         ObjectRef nextResult = ObjectRef.create(incoming.mapPartitions(new Serializable() {
            public static final long serialVersionUID = 0L;

            public final Iterator apply(Iterator iterator) {
               Driver$.MODULE$.initialize();
               List batch = (List)scala.collection.JavaConverters..MODULE$.seqAsJavaListConverter(iterator.map(new Serializable(this) {
                  public static final long serialVersionUID = 0L;

                  public final Map.Entry apply(Tuple2 pair) {
                     byte[] key = pair._1() == null ? "UNKNOWN_PARTITION".getBytes() : (byte[])pair._1();
                     return new Pair(key, pair._2());
                  }
               }).toList()).asJava();
               return (Iterator)scala.collection.JavaConverters..MODULE$.asScalaIteratorConverter(ClusterFunctionProvider.getClusterFunction().startBatch(batch)).asScala();
            }
         }, incoming.mapPartitions$default$2(), .MODULE$.apply(Record.class)));
         this.com$streamsets$pipeline$spark$Driver$$previousGeneratedRDDs().$plus$eq((RDD)nextResult.elem);
         ((RDD)nextResult.elem).cache().count();
         IntRef id = IntRef.create(0);
         this.transformers().foreach(new Serializable(nextResult, id) {
            public static final long serialVersionUID = 0L;
            private final ObjectRef nextResult$1;
            public final IntRef id$1;

            public final void apply(SparkTransformer transformer) {
               TransformResult result = transformer.transform(org.apache.spark.api.java.JavaRDD..MODULE$.fromRDD((RDD)this.nextResult$1.elem, .MODULE$.apply(Record.class)));
               Driver$.MODULE$.com$streamsets$pipeline$spark$Driver$$repartition$1(result.getErrors().rdd(), .MODULE$.apply(Tuple2.class)).foreachPartition(new Serializable(this) {
                  public static final long serialVersionUID = 0L;
                  // $FF: synthetic field
                  private final <undefinedtype> $outer;

                  public final void apply(Iterator batch) {
                     Driver$.MODULE$.initialize();
                     Iterator errors = batch.map(new Serializable(this) {
                        public static final long serialVersionUID = 0L;

                        public final Record apply(Tuple2 error) {
                           Record record = (Record)error._1();
                           record.getHeader().setAttribute(Driver$.MODULE$.com$streamsets$pipeline$spark$Driver$$ERROR_HEADER(), (String)error._2());
                           return record;
                        }
                     });
                     ClusterFunctionProvider.getClusterFunction().writeErrorRecords((java.util.Iterator)scala.collection.JavaConverters..MODULE$.asJavaIteratorConverter(errors).asJava(), this.$outer.id$1.elem);
                  }

                  public {
                     if ($outer == null) {
                        throw null;
                     } else {
                        this.$outer = $outer;
                     }
                  }
               });
               ObjectRef var10000 = this.nextResult$1;
               RDD qual$1 = Driver$.MODULE$.com$streamsets$pipeline$spark$Driver$$repartition$1(result.getResult().rdd(), .MODULE$.apply(Record.class));
               Function1 x$7 = new Serializable(this) {
                  public static final long serialVersionUID = 0L;
                  // $FF: synthetic field
                  private final <undefinedtype> $outer;

                  public final Iterator apply(Iterator batch) {
                     Driver$.MODULE$.initialize();
                     java.util.Iterator batchToForward = (java.util.Iterator)scala.collection.JavaConverters..MODULE$.asJavaIteratorConverter(batch).asJava();
                     return (Iterator)scala.collection.JavaConverters..MODULE$.asScalaIteratorConverter(ClusterFunctionProvider.getClusterFunction().forwardTransformedBatch(batchToForward, this.$outer.id$1.elem)).asScala();
                  }

                  public {
                     if ($outer == null) {
                        throw null;
                     } else {
                        this.$outer = $outer;
                     }
                  }
               };
               boolean x$8 = qual$1.mapPartitions$default$2();
               var10000.elem = qual$1.mapPartitions(x$7, x$8, .MODULE$.apply(Record.class)).cache();
               ((RDD)this.nextResult$1.elem).count();
               Driver$.MODULE$.com$streamsets$pipeline$spark$Driver$$previousGeneratedRDDs().$plus$eq((RDD)this.nextResult$1.elem);
               ++this.id$1.elem;
            }

            public {
               this.nextResult$1 = nextResult$1;
               this.id$1 = id$1;
            }
         });
         BoxesRunTime.boxToLong(((RDD)nextResult.elem).count());
      }
   }

   public synchronized void initialize() {
      if (!this.initialized()) {
         this.initialized_$eq(true);
      }
   }

   public final RDD com$streamsets$pipeline$spark$Driver$$repartition$1(RDD rdd, ClassTag evidence$1) {
      RDD var10000;
      if (rdd.partitions().length > this.partitionCount()) {
         var10000 = org.apache.spark.api.java.JavaRDD..MODULE$.fromRDD(rdd, evidence$1).coalesce(this.partitionCount()).rdd();
      } else if (rdd.partitions().length < this.partitionCount()) {
         int x$5 = this.partitionCount();
         Ordering x$6 = rdd.repartition$default$2(x$5);
         var10000 = rdd.repartition(x$5, x$6);
      } else {
         var10000 = rdd;
      }

      return var10000;
   }

   private Driver$() {
      MODULE$ = this;
      this.transformers = (ArrayBuffer)scala.collection.mutable.ArrayBuffer..MODULE$.apply(scala.collection.immutable.Nil..MODULE$);
      this.previousIncomingData = (Queue)scala.collection.mutable.Queue..MODULE$.apply(scala.collection.immutable.Nil..MODULE$);
      this.com$streamsets$pipeline$spark$Driver$$previousGeneratedRDDs = (Queue)scala.collection.mutable.Queue..MODULE$.apply(scala.collection.immutable.Nil..MODULE$);
      this.initialized = false;
      this.com$streamsets$pipeline$spark$Driver$$ERROR_HEADER = "streamsetsInternalClusterErrorReason";
      this.partitionCount = -1;
   }
}
