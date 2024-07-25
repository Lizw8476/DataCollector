package com.streamsets.pipeline.stage.processor.aggregation.aggregator;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.stage.processor.aggregation.WindowType;
import java.util.AbstractSequentialList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Set;

public class GroupByValueGaugeList extends AbstractSequentialList {
   private final WindowType windowType;
   private final GroupByAggregator aggregator;

   public GroupByValueGaugeList(WindowType windowType, GroupByAggregator aggregator) {
      Utils.checkArgument(aggregator instanceof GroupByAggregator, Utils.formatL("Aggregator '{}' is not a group-by aggregator", new Object[]{aggregator}));
      this.windowType = windowType;
      this.aggregator = aggregator;
   }

   public ListIterator listIterator(int index) {
      Set elements = new HashSet();
      List dataWindows = this.aggregator.getDataProvider().getDataWindows();
      Iterator var4 = dataWindows.iterator();

      while(var4.hasNext()) {
         AggregatorDataProvider.DataWindow dataWindow = (AggregatorDataProvider.DataWindow)var4.next();
         GroupByAggregator.Data aggregatorData = (GroupByAggregator.Data)dataWindow.getData(this.aggregator);
         elements.addAll(aggregatorData.getGroupByElements());
      }

      List elementsSorted = new ArrayList(elements);
      Collections.sort(elementsSorted);
      List groupByElementGauges = new ArrayList();
      Iterator var10 = elementsSorted.iterator();

      while(var10.hasNext()) {
         String element = (String)var10.next();
         groupByElementGauges.add(ImmutableMap.of(element, this.createGroupByElementEntry(this.aggregator, element, dataWindows)));
      }

      return groupByElementGauges.listIterator();
   }

   protected Map createGroupByElementEntry(GroupByAggregator aggregator, String elementName, List dataWindows) {
      Map data = new LinkedHashMap();
      if (this.windowType == WindowType.ROLLING) {
         Iterator var5 = dataWindows.iterator();

         while(var5.hasNext()) {
            AggregatorDataProvider.DataWindow dataWindow = (AggregatorDataProvider.DataWindow)var5.next();
            GroupByAggregator.Data aggregatorData = (GroupByAggregator.Data)dataWindow.getData(aggregator);
            AggregatorData groupByElementData = aggregatorData.getGroupByElementData(elementName);
            if (groupByElementData != null) {
               data.put(Long.toString(dataWindow.getEndTimeMillis()), (Number)groupByElementData.get());
            }
         }
      } else {
         long endTimeMillis = ((AggregatorDataProvider.DataWindow)dataWindows.get(dataWindows.size() - 1)).getEndTimeMillis();
         AggregatorData aggregatorDataForElement = null;
         Iterator var14 = dataWindows.iterator();

         while(var14.hasNext()) {
            AggregatorDataProvider.DataWindow dataWindow = (AggregatorDataProvider.DataWindow)var14.next();
            GroupByAggregator.Data aggregatorData = (GroupByAggregator.Data)dataWindow.getData(aggregator);
            AggregatorData groupByElementData = aggregatorData.getGroupByElementData(elementName);
            if (groupByElementData != null) {
               if (aggregatorDataForElement == null) {
                  aggregatorDataForElement = aggregator.createElementAggregatorData(elementName, endTimeMillis);
               }

               aggregatorDataForElement.aggregate(groupByElementData.getAggregatable());
            }
         }

         Number value = (Number)aggregatorDataForElement.get();
         data.put(Long.toString(endTimeMillis), value);
      }

      return data;
   }

   public int size() {
      return 1;
   }
}
