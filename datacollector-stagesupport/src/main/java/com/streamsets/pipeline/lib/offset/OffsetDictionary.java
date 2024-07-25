package com.streamsets.pipeline.lib.offset;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.concurrent.ConcurrentHashMap;

public class OffsetDictionary {
   private final Map<Class, OffsetChain> offsetDictionary = new ConcurrentHashMap();

   protected void loadChain(Class rootClass) {
      this.offsetDictionary.computeIfAbsent(rootClass, this::buildChain);
   }

   protected OffsetChain buildChain(Class rootClass) {
      OffsetChain offsetChain = new OffsetChain();
      OffsetMetadata annotation = (OffsetMetadata)rootClass.getDeclaredAnnotation(OffsetMetadata.class);
      if (annotation != null) {
         throw new StageException(OffsetError.OFFSET_009, new Object[]{rootClass.getName()});
      } else {
         Set declaredMethods = new HashSet();
         Method[] var5 = rootClass.getDeclaredMethods();
         int var6 = var5.length;

         for(int var7 = 0; var7 < var6; ++var7) {
            Method method = var5[var7];
            if (!method.getName().equals("$jacocoInit")) {
               declaredMethods.add(method);
            }
         }

         if (declaredMethods.size() > 0) {
            StringJoiner methods = new StringJoiner(" - ");
            Iterator var20 = declaredMethods.iterator();

            while(var20.hasNext()) {
               Method method = (Method)var20.next();
               methods.add(method.getName());
            }

            throw new StageException(OffsetError.OFFSET_010, new Object[]{rootClass.getName(), methods.toString()});
         } else {
            Class lastVersionClass;
            try {
               lastVersionClass = rootClass.getSuperclass();
            } catch (ClassCastException var15) {
               throw new StageException(OffsetError.OFFSET_014, new Object[]{rootClass.getName()});
            }

            annotation = (OffsetMetadata)lastVersionClass.getDeclaredAnnotation(OffsetMetadata.class);
            if (annotation == null) {
               throw new StageException(OffsetError.OFFSET_012, new Object[]{lastVersionClass, rootClass.getName()});
            } else {
               offsetChain.setCurrentVersion(annotation.version());
               Class versionClass = lastVersionClass;
               Type[] types = null;

               while(versionClass != null) {
                  annotation = (OffsetMetadata)versionClass.getDeclaredAnnotation(OffsetMetadata.class);
                  if (annotation == null) {
                     throw new StageException(OffsetError.OFFSET_012, new Object[]{lastVersionClass, rootClass.getName()});
                  }

                  Class handlerClass = annotation.handler();

                  try {
                     Type[] handleInterfaces = handlerClass.getGenericInterfaces();
                     Type[] var10 = handleInterfaces;
                     int var11 = handleInterfaces.length;

                     for(int var12 = 0; var12 < var11; ++var12) {
                        Type handlerInterface = var10[var12];
                        if (handlerInterface instanceof ParameterizedType) {
                           Class interfaceClass = (Class)((ParameterizedType)handlerInterface).getRawType();
                           if (OffsetHandler.class.isAssignableFrom(interfaceClass)) {
                              types = ((ParameterizedType)handlerInterface).getActualTypeArguments();
                              break;
                           }
                        }
                     }
                  } catch (ClassCastException var16) {
                     throw new StageException(OffsetError.OFFSET_015, new Object[]{handlerClass.getName()});
                  }

                  if (!offsetChain.getChainedClassList().isEmpty() && !offsetChain.getChainedClassList().contains(types[0])) {
                     throw new StageException(OffsetError.OFFSET_016, new Object[]{versionClass.getName(), types[0]});
                  }

                  if (versionClass != types[0]) {
                     throw new StageException(OffsetError.OFFSET_017, new Object[]{versionClass.getName(), types[0]});
                  }

                  if (offsetChain.getChainedClassList().contains(types[1]) && types[0] != types[1]) {
                     throw new StageException(OffsetError.OFFSET_018, new Object[]{versionClass.getName(), types[0]});
                  }

                  for(int i = 0; i < 2; ++i) {
                     if (!Offset.class.isAssignableFrom((Class)types[i])) {
                        throw new StageException(OffsetError.OFFSET_019, new Object[]{types[i], rootClass, versionClass});
                     }

                     if (!offsetChain.getChainedClassList().contains((Class)types[i])) {
                        offsetChain.getChainedClassList().add((Class)types[i]);
                     }
                  }

                  if (types[0] == types[1]) {
                     versionClass = null;
                  } else {
                     versionClass = (Class)types[1];
                  }
               }

               Iterator var25 = offsetChain.getChainedClassList().iterator();

               while(var25.hasNext()) {
                  Class offsetClass = (Class)var25.next();
                  annotation = (OffsetMetadata)offsetClass.getDeclaredAnnotation(OffsetMetadata.class);
                  offsetChain.getVersionDictionary().put(annotation.version(), offsetClass);
                  offsetChain.getOffsetDescriptorDictionary().putIfAbsent(offsetClass, new OffsetDescriptor());
                  ((OffsetDescriptor)offsetChain.getOffsetDescriptorDictionary().get(offsetClass)).getFieldsDictionary().addAll(this.obtainClassFields(offsetClass));
                  ((OffsetDescriptor)offsetChain.getOffsetDescriptorDictionary().get(offsetClass)).setHandler(annotation.handler());
               }

               annotation = (OffsetMetadata)lastVersionClass.getDeclaredAnnotation(OffsetMetadata.class);
               offsetChain.getOffsetDescriptorDictionary().putIfAbsent(rootClass, new OffsetDescriptor());
               ((OffsetDescriptor)offsetChain.getOffsetDescriptorDictionary().get(rootClass)).getFieldsDictionary().addAll(this.obtainClassFields(rootClass.getSuperclass()));
               ((OffsetDescriptor)offsetChain.getOffsetDescriptorDictionary().get(rootClass)).setHandler(annotation.handler());
               return offsetChain;
            }
         }
      }
   }

   private List obtainClassFields(Class offsetClass) {
      ArrayList fieldsList;
      for(fieldsList = new ArrayList(); offsetClass != Object.class; offsetClass = offsetClass.getSuperclass()) {
         Field[] var3 = offsetClass.getDeclaredFields();
         int var4 = var3.length;

         for(int var5 = 0; var5 < var4; ++var5) {
            Field field = var3[var5];
            if ((field.getModifiers() & 16) != 16 && (field.getModifiers() & 8) != 8 && field.getDeclaredAnnotation(JsonIncluded.class) != null) {
               fieldsList.add(field);
               field.setAccessible(true);
            }
         }
      }

      return fieldsList;
   }

   public final Class findOffsetClass(Class rootClass, String offsetVersion) {
      if (!this.offsetDictionary.containsKey(rootClass)) {
         throw new StageException(OffsetError.OFFSET_005, new Object[]{rootClass.getName()});
      } else {
         Class offsetClass;
         if (offsetVersion.equals(((OffsetChain)this.offsetDictionary.get(rootClass)).getCurrentVersion())) {
            offsetClass = rootClass;
         } else {
            offsetClass = (Class)((OffsetChain)this.offsetDictionary.get(rootClass)).getVersionDictionary().get(offsetVersion);
            if (offsetClass == null) {
               throw new StageException(OffsetError.OFFSET_006, new Object[]{offsetVersion, rootClass.getName()});
            }
         }

         return offsetClass;
      }
   }

   public final String findOffsetVersion(Class rootClass, Class offsetClass) {
      if (!this.offsetDictionary.containsKey(rootClass)) {
         throw new StageException(OffsetError.OFFSET_005, new Object[]{rootClass.getName()});
      } else {
         String offsetVersion;
         if (offsetClass == rootClass) {
            offsetVersion = ((OffsetChain)this.offsetDictionary.get(rootClass)).getCurrentVersion();
         } else {
            offsetVersion = (String)((OffsetChain)this.offsetDictionary.get(rootClass)).getVersionDictionary().inverse().get(offsetClass);
            if (offsetVersion == null) {
               throw new StageException(OffsetError.OFFSET_011, new Object[]{offsetClass.getName(), rootClass.getName()});
            }
         }

         return offsetVersion;
      }
   }

   public final Class findNextVersionClass(Class rootClass, Class offsetClass) {
      if (!this.offsetDictionary.containsKey(rootClass)) {
         throw new StageException(OffsetError.OFFSET_005, new Object[]{rootClass.getName()});
      } else {
         int offsetClassIndex = ((OffsetChain)this.offsetDictionary.get(rootClass)).getChainedClassList().indexOf(offsetClass);
         return offsetClassIndex > 0 ? (Class)((OffsetChain)this.offsetDictionary.get(rootClass)).getChainedClassList().get(offsetClassIndex - 1) : null;
      }
   }

   public final int getVersionsCardinal(Class rootClass) {
      if (!this.offsetDictionary.containsKey(rootClass)) {
         throw new StageException(OffsetError.OFFSET_005, new Object[]{rootClass.getName()});
      } else {
         return ((OffsetChain)this.offsetDictionary.get(rootClass)).getVersionDictionary().size();
      }
   }

   public List getOffsetClassFields(Class rootClass, Class offsetClass) {
      if (!this.offsetDictionary.containsKey(rootClass)) {
         throw new StageException(OffsetError.OFFSET_005, new Object[]{rootClass.getName()});
      } else {
         return ((OffsetDescriptor)((OffsetChain)this.offsetDictionary.get(rootClass)).getOffsetDescriptorDictionary().get(offsetClass)).getFieldsDictionary();
      }
   }

   public OffsetHandler getOffsetHandler(Class rootClass, Class offsetClass) {
      if (!this.offsetDictionary.containsKey(rootClass)) {
         throw new StageException(OffsetError.OFFSET_005, new Object[]{rootClass.getName()});
      } else {
         return ((OffsetDescriptor)((OffsetChain)this.offsetDictionary.get(rootClass)).getOffsetDescriptorDictionary().get(offsetClass)).getHandler();
      }
   }

   public Iterator getChainedClassIterator(Class rootClass) {
      if (!this.offsetDictionary.containsKey(rootClass)) {
         throw new StageException(OffsetError.OFFSET_005, new Object[]{rootClass.getName()});
      } else {
         return ((OffsetChain)this.offsetDictionary.get(rootClass)).getChainedClassList().iterator();
      }
   }
}
