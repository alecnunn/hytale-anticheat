package com.tenebrislabs.hytale.anticheat.util;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.entity.Entity;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import java.util.UUID;
import javax.annotation.Nullable;

/**
 * Utility class for working with entities using the ECS component system.
 * Provides helper methods to replace deprecated Entity methods.
 */
public class EntityUtil {

  /**
   * Get the UUID of an entity using the UUIDComponent.
   * Replacement for the deprecated Entity.getUuid() method.
   *
   * @param entity The entity to get the UUID from
   * @return The entity's UUID, or null if the entity hasn't been initialized
   */
  @Nullable
  public static UUID getUuid(Entity entity) {
    Ref<EntityStore> ref = entity.getReference();
    if (ref == null) {
      return null;
    }

    Store<EntityStore> store = ref.getStore();
    UUIDComponent uuidComponent = store.getComponent(ref, UUIDComponent.getComponentType());

    return uuidComponent != null ? uuidComponent.getUuid() : null;
  }

  /**
   * Get the TransformComponent of an entity.
   * Replacement for the deprecated Entity.getTransformComponent() method.
   *
   * @param entity The entity to get the transform from
   * @return The entity's TransformComponent, or null if not available
   */
  @Nullable
  public static TransformComponent getTransformComponent(Entity entity) {
    Ref<EntityStore> ref = entity.getReference();
    if (ref == null) {
      return null;
    }

    Store<EntityStore> store = ref.getStore();
    return store.getComponent(ref, TransformComponent.getComponentType());
  }
}
