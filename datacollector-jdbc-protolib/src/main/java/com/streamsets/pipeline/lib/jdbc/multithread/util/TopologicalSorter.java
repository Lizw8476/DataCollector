package com.streamsets.pipeline.lib.jdbc.multithread.util;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public final class TopologicalSorter<V> {
   private final DirectedGraph<V> directedGraph;
   private final Comparator<V> tieComparator;

   public TopologicalSorter(DirectedGraph<V> directedGraph, Comparator<V> tieComparator) {
      this.directedGraph = directedGraph;
      this.tieComparator = tieComparator;
   }

   public SortedSet<V> sort() {
      Map<V, Integer> vertexToSortedNumber = new HashMap();
      Map<V, Integer> inEdgesCount = new TreeMap();
      SortedSet<V> sortedSet = new TreeSet<V>((o1, o2) -> {
         Integer sortedNumber1 = (Integer)vertexToSortedNumber.get(o1);
         Integer sortedNumber2 = (Integer)vertexToSortedNumber.get(o2);
         if (sortedNumber1 == sortedNumber2) {
            return this.tieComparator != null ? this.tieComparator.compare(o1, o2) : -1;
         } else {
            return sortedNumber1.compareTo(sortedNumber2);
         }
      });
      this.directedGraph.vertices().forEach((vertex) -> {
         Collection<V> inwardVertices = this.directedGraph.getInwardEdgeVertices(vertex);
         inEdgesCount.put(vertex, inwardVertices.size());
      });
      Queue<V> currentVertices = (Queue)inEdgesCount.keySet().stream().filter((v) -> {
         return (Integer)inEdgesCount.get(v) == 0;
      }).collect(Collectors.toCollection(LinkedList::new));
      AtomicInteger order = new AtomicInteger(0);

      while(!currentVertices.isEmpty()) {
         V currentVertex = currentVertices.poll();
         vertexToSortedNumber.put(currentVertex, order.getAndIncrement());
         sortedSet.add(currentVertex);
         this.directedGraph.getOutwardEdgeVertices(currentVertex).forEach((neighbor) -> {
            int inDegree = (Integer)inEdgesCount.get(neighbor);
            --inDegree;
            if (inDegree == 0) {
               currentVertices.add(neighbor);
            }

            inEdgesCount.put(neighbor, inDegree);
         });
      }

      Utils.checkState(sortedSet.size() == this.directedGraph.vertices().size(), "Graph contains cycles");
      return sortedSet;
   }
}
