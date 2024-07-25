package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class GroupByAggregator extends Aggregator {
   private final Class aggregatorKlass;
   private final Aggregators aggregators;

   GroupByAggregator(String name, Class aggregatorKlass, Aggregators aggregators) {
      super(aggregators.getAggregatorUnit(aggregatorKlass), name);
      this.aggregators = aggregators;
      this.aggregatorKlass = aggregatorKlass;
   }

   protected Class getAggregatorClass() {
      return this.aggregatorKlass;
   }

   protected Aggregators getAggregators() {
      return this.aggregators;
   }

   public AggregatorData createAggregatorData(long timeWindowMillis) {
      return new Data(this.getName(), timeWindowMillis);
   }

   public AggregatorData createElementAggregatorData(String elementName, long timeWindowMillis) {
      return this.aggregators.createAggregatorData(this.getAggregatorClass(), elementName, timeWindowMillis);
   }

   public void process(String group, Object value) {
      this.getData().process(ImmutableMap.of(group, value));
   }

   class Data extends AggregatorData<GroupByAggregator, Map> {
      private final Map<String, AggregatorData> groups = new HashMap();
      private final ReentrantReadWriteLock rwLock = new ReentrantReadWriteLock(true);

      public Data(String name, long time) {
         super(name, time);
      }

      public String getName() {
         return GroupByAggregator.this.getName();
      }

      public void process(Map value) {
         Iterator var2 = value.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry entry = (Map.Entry)var2.next();
            this.process((String)entry.getKey(), entry.getValue());
         }

      }

      protected void process(String group, Object value) {
         this.rwLock.writeLock().lock();

         AggregatorData aggregatorData;
         try {
            aggregatorData = (AggregatorData)this.groups.computeIfAbsent(group, (k) -> {
               return GroupByAggregator.this.createElementAggregatorData(group, this.getTime());
            });
         } finally {
            this.rwLock.writeLock().unlock();
         }

         aggregatorData.process(value);
      }

      public Map get() {
         this.rwLock.readLock().lock();

         try {
            Map map = new HashMap();
            Iterator var2 = this.groups.entrySet().iterator();

            while(var2.hasNext()) {
               Map.Entry group = (Map.Entry)var2.next();
               map.put((String)group.getKey(), ((AggregatorData)group.getValue()).get());
            }

            return map;
         } finally {
            this.rwLock.readLock().unlock();
         }
      }

      public AggregatorData getGroupByElementData(String groupName) {
         this.rwLock.readLock().lock();

         AggregatorData var2;
         try {
            var2 = (AggregatorData)this.groups.get(groupName);
         } finally {
            this.rwLock.readLock().unlock();
         }

         return var2;
      }

      public Set getGroupByElements() {
         this.rwLock.readLock().lock();

         HashSet var1;
         try {
            var1 = new HashSet(this.groups.keySet());
         } finally {
            this.rwLock.readLock().unlock();
         }

         return var1;
      }

      public Aggregator.Aggregatable getAggregatable() {
         GroupByAggregatable aggregatable = (new GroupByAggregatable()).setName(this.getName());
         this.rwLock.readLock().lock();

         try {
            Map aggregatableGroups = new HashMap();
            Iterator var3 = this.groups.entrySet().iterator();

            while(var3.hasNext()) {
               Map.Entry group = (Map.Entry)var3.next();
               aggregatableGroups.put((String)group.getKey(), ((AggregatorData)group.getValue()).getAggregatable());
            }

            aggregatable.setGroups(aggregatableGroups);
            return aggregatable;
         } finally {
            this.rwLock.readLock().unlock();
         }
      }

      public void aggregate(Aggregator.Aggregatable aggregatable) {
         Utils.checkNotNull(aggregatable, "aggregatable");
         Utils.checkArgument(this.getName().equals(aggregatable.getName()), Utils.formatL("Aggregable '{}' does not match this aggregation '{}", new Object[]{aggregatable.getName(), this.getName()}));
         Utils.checkArgument(aggregatable instanceof GroupByAggregatable, Utils.formatL("Aggregatable '{}' is a '{}' it should be '{}'", new Object[]{this.getName(), aggregatable.getClass().getSimpleName(), GroupByAggregatable.class.getSimpleName()}));
         this.rwLock.writeLock().lock();

         try {
            Iterator var2 = ((GroupByAggregatable)aggregatable).getGroups().entrySet().iterator();

            while(var2.hasNext()) {
               Map.Entry entry = (Map.Entry)var2.next();
               AggregatorData aggregatorData = (AggregatorData)this.groups.computeIfAbsent((String)entry.getKey(), (groupByElementName) -> {
                  return GroupByAggregator.this.createElementAggregatorData(groupByElementName, this.getTime());
               });
               aggregatorData.aggregate((Aggregator.Aggregatable)entry.getValue());
            }
         } finally {
            this.rwLock.writeLock().unlock();
         }

      }
   }

   public static class GroupByAggregatable implements Aggregator.Aggregatable {
      private String name;
      private Map groups;

      public String getName() {
         return this.name;
      }

      public GroupByAggregatable setName(String name) {
         this.name = name;
         return this;
      }

      public Map getGroups() {
         return this.groups;
      }

      public GroupByAggregatable setGroups(Map groups) {
         this.groups = groups;
         return this;
      }
   }
}
