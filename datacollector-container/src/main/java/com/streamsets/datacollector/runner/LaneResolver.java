package com.streamsets.datacollector.runner;

import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class LaneResolver {
   static final int POSTFIX_LEN = 3;
   static final String SEPARATOR = "::";
   static final String STAGE_OUT = "::s";
   static final String OBSERVER_OUT = "::o";
   static final String MULTIPLEXER_OUT = "::m";
   static final String ROUTING_SEPARATOR = "--";
   private final List stages;

   private static void validatePostFix(String postFix) {
      Utils.checkState(postFix.length() == 3, Utils.format("'{}' invalid length, it should be '{}'", new Object[]{postFix, 3}));
   }

   static List getPostFixed(List lanes, String postfix) {
      List postFixed = new ArrayList(lanes.size());
      Iterator var3 = lanes.iterator();

      while(var3.hasNext()) {
         String lane = (String)var3.next();
         postFixed.add(lane + postfix);
      }

      return ImmutableList.copyOf(postFixed);
   }

   static String createLane(String from, String to, String stageName) {
      return from + "--" + to + "::" + stageName;
   }

   public LaneResolver(List stages) {
      this.stages = stages;
   }

   public List getStageInputLanes(int idx) {
      List list = new ArrayList();
      Iterator var3 = ((StageRuntime)this.stages.get(idx)).getConfiguration().getInputLanes().iterator();

      while(var3.hasNext()) {
         String input = (String)var3.next();

         for(int i = 0; i < idx; ++i) {
            Iterator var6 = ((StageRuntime)this.stages.get(i)).getConfiguration().getOutputAndEventLanes().iterator();

            while(var6.hasNext()) {
               String output = (String)var6.next();
               if (output.equals(input)) {
                  list.add(createLane(output, ((StageRuntime)this.stages.get(idx)).getInfo().getInstanceName(), ((StageRuntime)this.stages.get(i)).getInfo().getInstanceName()));
               }
            }
         }
      }

      return getPostFixed(list, "::m");
   }

   public List getStageOutputLanes(int idx) {
      return getPostFixed(((StageRuntime)this.stages.get(idx)).getConfiguration().getOutputLanes(), "::s");
   }

   public List getStageEventLanes(int idx) {
      return getPostFixed(((StageRuntime)this.stages.get(idx)).getConfiguration().getEventLanes(), "::s");
   }

   public List getObserverInputLanes(int idx) {
      return getPostFixed(((StageRuntime)this.stages.get(idx)).getConfiguration().getOutputAndEventLanes(), "::s");
   }

   public List getObserverOutputLanes(int idx) {
      return getPostFixed(((StageRuntime)this.stages.get(idx)).getConfiguration().getOutputAndEventLanes(), "::o");
   }

   public List getMultiplexerInputLanes(int idx) {
      return this.getObserverOutputLanes(idx);
   }

   public List getMultiplexerOutputLanes(int idx) {
      List list = new ArrayList();
      Iterator var3 = ((StageRuntime)this.stages.get(idx)).getConfiguration().getOutputAndEventLanes().iterator();

      while(var3.hasNext()) {
         String output = (String)var3.next();

         for(int i = idx + 1; i < this.stages.size(); ++i) {
            Iterator var6 = ((StageRuntime)this.stages.get(i)).getConfiguration().getInputLanes().iterator();

            while(var6.hasNext()) {
               String input = (String)var6.next();
               if (input.equals(output)) {
                  list.add(createLane(output, ((StageRuntime)this.stages.get(i)).getInfo().getInstanceName(), ((StageRuntime)this.stages.get(idx)).getInfo().getInstanceName()));
               }
            }
         }
      }

      return getPostFixed(list, "::m");
   }

   public static List getMatchingOutputLanes(String source, List output) {
      String prefix = source + "--";
      List list = new ArrayList();
      Iterator var4 = output.iterator();

      while(var4.hasNext()) {
         String lane = (String)var4.next();
         if (lane.startsWith(prefix)) {
            list.add(lane);
         }
      }

      return list;
   }

   public String toString() {
      List names = new ArrayList(this.stages.size());
      Iterator var2 = this.stages.iterator();

      while(var2.hasNext()) {
         StageRuntime stage = (StageRuntime)var2.next();
         names.add(stage.getInfo().getInstanceName());
      }

      return Utils.format("LaneResolver[stages='{}']", new Object[]{names});
   }

   public static String getPostFixedLaneForObserver(String laneName) {
      return laneName + "::s";
   }

   public static String removePostFixFromLane(String laneName) {
      return laneName.substring(0, laneName.length() - 3);
   }

   static {
      validatePostFix("::s");
      validatePostFix("::o");
      validatePostFix("::m");
   }
}
