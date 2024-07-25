package com.streamsets.pipeline.lib.jdbc.multithread.util;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class DirectedGraph<V> {
   private final Multimap<V, V> outwardEdgeVertices = HashMultimap.create();
   private final Multimap<V, V> inwardEdgesVertices = HashMultimap.create();
   private final Set<V> vertices = new HashSet();

   public Set<V> vertices() {
      return this.vertices;
   }

   public Collection<V> getOutwardEdgeVertices(V vertex) {
      Collection outwardEdgeVerticesForVertex = this.outwardEdgeVertices.get(vertex);
      return (Collection)(outwardEdgeVerticesForVertex != null ? outwardEdgeVerticesForVertex : Collections.emptySet());
   }

   public Collection<V> getInwardEdgeVertices(V vertex) {
      Collection<V> inwardEdgeVerticesForVertex = this.inwardEdgesVertices.get(vertex);
      return (Collection<V>)(inwardEdgeVerticesForVertex != null ? inwardEdgeVerticesForVertex : Collections.emptySet());
   }

   public boolean addVertex(V vertex) {
      return this.vertices.add(vertex);
   }

   public void addDirectedEdge(V vertex1, V vertex2) {
      this.addVertex(vertex1);
      this.addVertex(vertex2);
      this.outwardEdgeVertices.put(vertex1, vertex2);
      this.inwardEdgesVertices.put(vertex2, vertex1);
   }
}
