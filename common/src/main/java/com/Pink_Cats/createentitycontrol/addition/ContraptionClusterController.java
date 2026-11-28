package com.Pink_Cats.createentitycontrol.addition;

import com.Pink_Cats.createentitycontrol.Config;
import com.Pink_Cats.createentitycontrol.platform.ContraptionClusterPlatform;
import com.Pink_Cats.createentitycontrol.platform.StructureBlockInfoCompat;
import com.mojang.logging.LogUtils;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.infrastructure.config.AllConfigs;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import net.minecraft.core.BlockPos;
import com.Pink_Cats.createentitycontrol.platform.ChatCompat;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import java.util.*;

public final class ContraptionClusterController {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int HINT_GOLD = 0xE7CD73;
    private static final long SNAPSHOT_REFRESH_INTERVAL = 20L;
    private static final long BLOCKED_CLUSTER_DURATION = 10L;
    private static final long CLEANUP_INTERVAL = 20L;
    private static final long LOCAL_NOTIFY_COOLDOWN = 100L;
    private static final int GLOBAL_NOTIFY_PLAYER_READY_TICKS = 40;
    private static final int OVERLAY_SYNC_DURATION = 60;

    private static final Map<UUID, ContraptionSnapshot> SNAPSHOTS = new HashMap<>();
    private static final Map<UUID, Long> BLOCKED_UNTIL = new HashMap<>();
    private static final Map<UUID, Long> NEXT_VALIDATION_TICK = new HashMap<>();
    private static final Map<UUID, ClusterLimitState> CLUSTER_LIMIT_STATES = new HashMap<>();
    private static final Map<String, Long> LOCAL_NOTIFY_UNTIL = new HashMap<>();
    private static final Map<String, Long> GLOBAL_NOTIFY_UNTIL = new HashMap<>();
    private static final Map<String, Long> DIAGNOSTIC_LOG_UNTIL = new HashMap<>();
    private static long nextCleanupTick = Long.MIN_VALUE;

    private ContraptionClusterController() {
    }

    public static void tick(AbstractContraptionEntity entity) {
        if (entity == null || !entity.isAlive() || isExcluded(entity)) {
            return;
        }

        Level level = ContraptionClusterPlatform.level(entity);
        if (level.isClientSide) {
            return;
        }

        long gameTime = level.getGameTime();
        cleanup(gameTime);

        Long blockedUntil = BLOCKED_UNTIL.get(entity.getUUID());
        if (blockedUntil != null && blockedUntil >= gameTime) {
            freeze(entity);
            return;
        }

        Long nextValidationTick = NEXT_VALIDATION_TICK.get(entity.getUUID());
        if (nextValidationTick != null && nextValidationTick > gameTime) {
            return;
        }

        Set<AbstractContraptionEntity> cluster = collectCluster(entity);
        long validUntilTick = gameTime + getValidationIntervalTicks();
        if (cluster.size() <= 1) {
            markValidationResult(cluster, validUntilTick, false);
            return;
        }

        ClusterStats stats = buildClusterStats(cluster, gameTime);
        ClusterLimitViolation violation = findLimitViolation(cluster, gameTime, stats);
        if (violation == null) {
            markValidationResult(cluster, validUntilTick, false);
            return;
        }

        markValidationResult(cluster, validUntilTick, true);
        long nextAllowedTick = gameTime + BLOCKED_CLUSTER_DURATION;
        for (AbstractContraptionEntity member : cluster) {
            BLOCKED_UNTIL.put(member.getUUID(), nextAllowedTick);
            freeze(member);
        }

        logViolation(cluster, stats, violation, gameTime);

        notifyPlayers(cluster, stats, violation, gameTime);
    }

    public static void invalidateLimitChecks() {
        BLOCKED_UNTIL.clear();
        NEXT_VALIDATION_TICK.clear();
        CLUSTER_LIMIT_STATES.clear();
    }

    public static void forget(AbstractContraptionEntity entity) {
        if (entity == null) {
            return;
        }
        SNAPSHOTS.remove(entity.getUUID());
        BLOCKED_UNTIL.remove(entity.getUUID());
        NEXT_VALIDATION_TICK.remove(entity.getUUID());
        CLUSTER_LIMIT_STATES.remove(entity.getUUID());
    }

    public static boolean isOverLimit(AbstractContraptionEntity entity) {
        if (entity == null || !entity.isAlive() || isExcluded(entity)) {
            return false;
        }

        Level level = ContraptionClusterPlatform.level(entity);
        if (level.isClientSide) {
            return false;
        }

        long gameTime = level.getGameTime();
        cleanup(gameTime);

        Long blockedUntil = BLOCKED_UNTIL.get(entity.getUUID());
        if (blockedUntil != null && blockedUntil >= gameTime) {
            return true;
        }

        ClusterLimitState cachedState = CLUSTER_LIMIT_STATES.get(entity.getUUID());
        if (cachedState != null && cachedState.validUntilTick >= gameTime) {
            return cachedState.overLimit;
        }

        Set<AbstractContraptionEntity> cluster = collectCluster(entity);
        if (cluster.isEmpty()) {
            return false;
        }

        long validUntilTick = gameTime + getValidationIntervalTicks();
        if (cluster.size() <= 1) {
            markValidationResult(cluster, validUntilTick, false);
            return false;
        }

        ClusterStats stats = buildClusterStats(cluster, gameTime);
        boolean overLimit = findLimitViolation(cluster, gameTime, stats) != null;
        markValidationResult(cluster, validUntilTick, overLimit);
        return overLimit;
    }

    private static boolean isExcluded(AbstractContraptionEntity entity) {
        return entity.getContraption() == null || entity instanceof CarriageContraptionEntity;
    }

    private static void cleanup(long gameTime) {
        if (gameTime < nextCleanupTick) {
            return;
        }
        nextCleanupTick = gameTime + CLEANUP_INTERVAL;
        BLOCKED_UNTIL.entrySet().removeIf(entry -> entry.getValue() < gameTime);
        NEXT_VALIDATION_TICK.entrySet().removeIf(entry -> entry.getValue() < gameTime);
        CLUSTER_LIMIT_STATES.entrySet().removeIf(entry -> entry.getValue().validUntilTick < gameTime);
        SNAPSHOTS.entrySet().removeIf(entry -> entry.getValue().expiresAtTick < gameTime);
        LOCAL_NOTIFY_UNTIL.entrySet().removeIf(entry -> entry.getValue() < gameTime);
        GLOBAL_NOTIFY_UNTIL.entrySet().removeIf(entry -> entry.getValue() < gameTime);
        DIAGNOSTIC_LOG_UNTIL.entrySet().removeIf(entry -> entry.getValue() < gameTime);
    }

    private static void markValidationResult(Set<AbstractContraptionEntity> cluster, long validUntilTick, boolean overLimit) {
        ClusterLimitState state = new ClusterLimitState(overLimit, validUntilTick);
        for (AbstractContraptionEntity member : cluster) {
            UUID memberId = member.getUUID();
            NEXT_VALIDATION_TICK.put(memberId, validUntilTick);
            CLUSTER_LIMIT_STATES.put(memberId, state);
        }
    }

    private static long getValidationIntervalTicks() {
        return Math.max(1L, Config.contraption_cluster_scan_interval_seconds) * 20L;
    }

    private static long getGlobalNotifyCooldownTicks() {
        return Math.max(1L, Config.contraption_cluster_global_notify_cooldown_minutes) * 60L * 20L;
    }

    private static Set<AbstractContraptionEntity> collectCluster(AbstractContraptionEntity root) {
        Set<AbstractContraptionEntity> cluster = new HashSet<>();
        if (!Config.contraption_cluster_chain_detection) {
            cluster.add(root);
            return cluster;
        }

        Deque<AbstractContraptionEntity> queue = new ArrayDeque<>();
        queue.add(root);

        while (!queue.isEmpty()) {
            AbstractContraptionEntity current = queue.poll();
            if (current == null || !current.isAlive() || isExcluded(current) || !cluster.add(current)) {
                continue;
            }

            AABB searchBox = current.getBoundingBox().inflate(Config.contraption_cluster_scan_radius);
            List<AbstractContraptionEntity> nearby = ContraptionClusterPlatform.level(current).getEntitiesOfClass(
                    AbstractContraptionEntity.class,
                    searchBox,
                    other -> other != current && other.isAlive() && !isExcluded(other)
            );

            queue.addAll(nearby);
        }

        return cluster;
    }

    private static ClusterStats buildClusterStats(Set<AbstractContraptionEntity> cluster, long gameTime) {
        Map<String, Integer> blockCounts = new HashMap<>();
        int totalBlocks = 0;
        int totalStability = 0;
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;

        for (AbstractContraptionEntity entity : cluster) {
            ContraptionSnapshot snapshot = getSnapshot(entity, gameTime);
            totalBlocks += snapshot.totalBlocks;
            totalStability += snapshot.totalStability;

            mergeCounts(blockCounts, snapshot.blockCounts);

            AABB box = entity.getBoundingBox();
            minX = Math.min(minX, box.minX);
            minY = Math.min(minY, box.minY);
            minZ = Math.min(minZ, box.minZ);
            maxX = Math.max(maxX, box.maxX);
            maxY = Math.max(maxY, box.maxY);
            maxZ = Math.max(maxZ, box.maxZ);
        }

        return new ClusterStats(blockCounts, totalBlocks, totalStability, minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static ContraptionSnapshot getSnapshot(AbstractContraptionEntity entity, long gameTime) {
        ContraptionSnapshot snapshot = SNAPSHOTS.get(entity.getUUID());
        if (snapshot != null && snapshot.expiresAtTick >= gameTime) {
            return snapshot;
        }

        Contraption contraption = entity.getContraption();
        Map<String, Integer> blockCounts = new HashMap<>();
        int totalBlocks = 0;
        int minBlockX = Integer.MAX_VALUE;
        int minBlockY = Integer.MAX_VALUE;
        int minBlockZ = Integer.MAX_VALUE;
        int maxBlockX = Integer.MIN_VALUE;
        int maxBlockY = Integer.MIN_VALUE;
        int maxBlockZ = Integer.MIN_VALUE;

        Collection<StructureTemplate.StructureBlockInfo> blocks = contraption.getBlocks().values();
        for (StructureTemplate.StructureBlockInfo blockInfo : blocks) {
            String blockName = extractBlockName(blockInfo);
            blockCounts.put(blockName, blockCounts.getOrDefault(blockName, 0) + 1);
            BlockPos pos = StructureBlockInfoCompat.pos(blockInfo);
            minBlockX = Math.min(minBlockX, pos.getX());
            minBlockY = Math.min(minBlockY, pos.getY());
            minBlockZ = Math.min(minBlockZ, pos.getZ());
            maxBlockX = Math.max(maxBlockX, pos.getX());
            maxBlockY = Math.max(maxBlockY, pos.getY());
            maxBlockZ = Math.max(maxBlockZ, pos.getZ());
            totalBlocks++;
        }

        if (totalBlocks == 0) {
            minBlockX = minBlockY = minBlockZ = 0;
            maxBlockX = maxBlockY = maxBlockZ = 0;
        }

        int totalStability = calculateStability(blockCounts);
        snapshot = new ContraptionSnapshot(
                blockCounts,
                totalBlocks,
                totalStability,
                minBlockX,
                minBlockY,
                minBlockZ,
                maxBlockX,
                maxBlockY,
                maxBlockZ,
                gameTime + SNAPSHOT_REFRESH_INTERVAL);
        SNAPSHOTS.put(entity.getUUID(), snapshot);
        return snapshot;
    }

    private static ClusterLimitViolation findLimitViolation(Set<AbstractContraptionEntity> cluster, long gameTime, ClusterStats stats) {
        for (List<Object> limitEntry : Config.blocksLimitValues) {
            String selector = (String) limitEntry.get(0);
            int allowedCount = ((Number) limitEntry.get(1)).intValue();
            int clusterAllowedCount = Math.max(0, (int) Math.floor(allowedCount * Config.contraption_cluster_block_limit_multiplier));
            int actualCount = Config.countMatchingBlocks(stats.blockCounts, selector);
            if (actualCount > clusterAllowedCount) {
                return violation(
                        "message.createentitycontrol.cluster_blocked.reason.block_limit",
                        null,
                        BlockSelectorDetails.describeLimitSelector(selector, stats.blockCounts, ContraptionClusterController::translateBlockName),
                        Integer.toString(actualCount),
                        Integer.toString(clusterAllowedCount));
            }
        }

        for (AbstractContraptionEntity entity : cluster) {
            ContraptionSnapshot snapshot = getSnapshot(entity, gameTime);
            if (snapshot.totalBlocks > AllConfigs.server().kinetics.maxBlocksMoved.get()) {
                return violation(
                        "message.createentitycontrol.cluster_blocked.reason.total_blocks",
                        entity,
                        Integer.toString(snapshot.totalBlocks),
                        Integer.toString(AllConfigs.server().kinetics.maxBlocksMoved.get()));
            }

            if (Config.enableBlockEntityExperimentPara && snapshot.totalStability > Config.block_entity_max_stabilize_count) {
                return violation(
                        "message.createentitycontrol.cluster_blocked.reason.stability",
                        entity,
                        Integer.toString(snapshot.totalStability),
                        Integer.toString(Config.block_entity_max_stabilize_count));
            }

            if (snapshot.spanX() > Config.blockEntityXZMaxLength) {
                return violation(
                        "message.createentitycontrol.cluster_blocked.reason.span_x",
                        entity,
                        Integer.toString(snapshot.spanX()),
                        Integer.toString(Config.blockEntityXZMaxLength));
            }

            if (snapshot.spanY() > Config.blockEntityYMaxLength) {
                return violation(
                        "message.createentitycontrol.cluster_blocked.reason.span_y",
                        entity,
                        Integer.toString(snapshot.spanY()),
                        Integer.toString(Config.blockEntityYMaxLength));
            }

            if (snapshot.spanZ() > Config.blockEntityXZMaxLength) {
                return violation(
                        "message.createentitycontrol.cluster_blocked.reason.span_z",
                        entity,
                        Integer.toString(snapshot.spanZ()),
                        Integer.toString(Config.blockEntityXZMaxLength));
            }
        }

        return null;
    }

    private static ClusterLimitViolation violation(String translationKey, AbstractContraptionEntity target, Object... arguments) {
        return new ClusterLimitViolation(translationKey, arguments, target);
    }

    private static void freeze(AbstractContraptionEntity entity) {
        entity.setContraptionMotion(Vec3.ZERO);
        entity.setDeltaMovement(Vec3.ZERO);

        if (entity instanceof CarriageContraptionEntity carriageEntity) {
            freezeTrain(carriageEntity);
        }

        Entity vehicle = entity.getVehicle();
        if (vehicle instanceof AbstractMinecart minecart) {
            minecart.setDeltaMovement(Vec3.ZERO);
        }
    }

    private static void freezeTrain(CarriageContraptionEntity carriageEntity) {
        Carriage carriage = carriageEntity.getCarriage();
        if (carriage == null || carriage.train == null) {
            return;
        }

        Train train = carriage.train;
        train.speed = 0.0D;
        train.targetSpeed = 0.0D;
        train.throttle = 0.0D;
        train.speedBeforeStall = 0.0D;
        train.manualTick = false;
        train.manualSteer = TravellingPoint.SteerDirection.NONE;
        train.backwardsDriver = null;

        for (Carriage trainCarriage : train.carriages) {
            trainCarriage.blocked = true;
            trainCarriage.stalled = true;
        }

        if (Config.debug) {
            LOGGER.info(
                    "cluster-train-freeze trainId={} carriageIndex={} speed={} targetSpeed={} throttle={}",
                    train.id,
                    carriageEntity.carriageIndex,
                    train.speed,
                    train.targetSpeed,
                    train.throttle
            );
        }
    }

    private static void notifyPlayers(Set<AbstractContraptionEntity> cluster, ClusterStats stats, ClusterLimitViolation violation, long gameTime) {
        if (cluster.isEmpty()) {
            return;
        }

        AbstractContraptionEntity sample = cluster.iterator().next();
        Component location = buildLocationComponent(stats, violation, sample);
        String clusterKey = createClusterKey(cluster);
        long localNotifyUntil = LOCAL_NOTIFY_UNTIL.getOrDefault(clusterKey, Long.MIN_VALUE);
        if (localNotifyUntil < gameTime) {
            LOCAL_NOTIFY_UNTIL.put(clusterKey, gameTime + LOCAL_NOTIFY_COOLDOWN);
            Vec3 center = stats.center();
            Component nearbyMessage = gold(ChatCompat.translatable(
                    "message.createentitycontrol.cluster_blocked.nearby.actionbar",
                    buildReasonComponent(violation)
            ));

            AABB notifyBox = new AABB(center, center).inflate(Config.contraption_cluster_local_notify_radius);
            for (ServerPlayer player : ContraptionClusterPlatform.level(sample).getEntitiesOfClass(ServerPlayer.class, notifyBox, ServerPlayer::isAlive)) {
                if (isLookingAtCluster(player, cluster)) {
                    continue;
                }
                player.displayClientMessage(nearbyMessage, true);
            }
        }

        syncOverlay(cluster, violation, location, sample);

        if (!Config.contraption_cluster_global_notify_enabled) {
            return;
        }

        MinecraftServer server = ContraptionClusterPlatform.level(sample).getServer();
        if (server == null) {
            return;
        }

        List<ServerPlayer> readyPlayers = getReadyPlayers(server);
        if (readyPlayers.isEmpty()) {
            if (Config.debug) {
                LOGGER.info(
                        "cluster-global-notify deferred clusterKey={} reason=no_ready_players minTicks={}",
                        clusterKey,
                        GLOBAL_NOTIFY_PLAYER_READY_TICKS
                );
            }
            return;
        }

        long globalNotifyUntil = GLOBAL_NOTIFY_UNTIL.getOrDefault(clusterKey, Long.MIN_VALUE);
        if (globalNotifyUntil < gameTime) {
            long nextAllowedTick = gameTime + getGlobalNotifyCooldownTicks();
            GLOBAL_NOTIFY_UNTIL.put(clusterKey, nextAllowedTick);
            Component nearbyPlayers = buildNearbyPlayersComponent(stats, sample);
            List<Component> globalLines = buildGlobalNotificationLines(violation, location, nearbyPlayers);
            for (ServerPlayer player : readyPlayers) {
                if (Config.debug) {
                    LOGGER.info(
                            "cluster-global-notify deliver clusterKey={} player={} lines={}",
                            clusterKey,
                            player.getGameProfile().getName(),
                            globalLines.size()
                    );
                }
                for (Component line : globalLines) {
                    ChatCompat.sendSystemMessage(player, line);
                }
            }
            if (Config.debug) {
                LOGGER.info("cluster-global-notify sent clusterKey={} nextAllowedTick={}", clusterKey, nextAllowedTick);
            }
        }
    }

    private static List<Component> buildGlobalNotificationLines(ClusterLimitViolation violation, Component location, Component nearbyPlayers) {
        MutableComponent summary = gold(ChatCompat.translatable(
                "message.createentitycontrol.cluster_blocked.global.summary",
                buildReasonComponent(violation)
        ));
        MutableComponent locationLine = gold(ChatCompat.translatable("message.createentitycontrol.cluster_blocked.global.location", location));
        MutableComponent playersLine = gold(ChatCompat.translatable("message.createentitycontrol.cluster_blocked.global.players", nearbyPlayers));
        return List.of(summary, locationLine, playersLine);
    }

    private static void syncOverlay(Set<AbstractContraptionEntity> cluster, ClusterLimitViolation violation, Component location, AbstractContraptionEntity sample) {
        Vec3 center = sample.position();
        AABB notifyBox = new AABB(center, center).inflate(Config.contraption_cluster_local_notify_radius);
        List<Integer> entityIds = new ArrayList<>(cluster.size());
        for (AbstractContraptionEntity entity : cluster) {
            entityIds.add(entity.getId());
        }

        Component reason = buildReasonComponent(violation);
        for (ServerPlayer player : ContraptionClusterPlatform.level(sample).getEntitiesOfClass(ServerPlayer.class, notifyBox, ServerPlayer::isAlive)) {
            ContraptionClusterPlatform.sendClusterBlocked(player, entityIds, reason, location, OVERLAY_SYNC_DURATION);
        }
    }

    private static Component buildReasonComponent(ClusterLimitViolation violation) {
        MutableComponent reason = ChatCompat.translatable(violation.translationKey, violation.arguments);
        if (violation.target != null) {
            reason.append(ChatCompat.literal(" | " + buildShortTargetDetail(violation.target)));
        }
        return reason;
    }

    private static MutableComponent gold(MutableComponent component) {
        return component.setStyle(Style.EMPTY.withColor(TextColor.fromRgb(HINT_GOLD)));
    }

    private static String createClusterKey(Set<AbstractContraptionEntity> cluster) {
        List<String> ids = new ArrayList<>();
        for (AbstractContraptionEntity entity : cluster) {
            ids.add(entity.getUUID().toString());
        }
        ids.sort(String::compareTo);
        return String.join("|", ids);
    }

    private static void mergeCounts(Map<String, Integer> merged, Map<String, Integer> source) {
        for (Map.Entry<String, Integer> entry : source.entrySet()) {
            merged.merge(entry.getKey(), entry.getValue(), Integer::sum);
        }
    }

    private static int calculateStability(Map<String, Integer> blockCounts) {
        int totalStability = 0;
        for (Map.Entry<String, Integer> entry : blockCounts.entrySet()) {
            totalStability += entry.getValue() * Config.resolveStability(entry.getKey());
        }
        return totalStability;
    }

    private static String extractBlockName(StructureTemplate.StructureBlockInfo blockInfo) {
        return Config.blockName(StructureBlockInfoCompat.state(blockInfo));
    }

    private static Component translateBlockName(String selector) {
        return ContraptionClusterPlatform.translateBlockName(selector);
    }

    private static Component buildLocationComponent(ClusterStats stats, ClusterLimitViolation violation, AbstractContraptionEntity sample) {
        Vec3 center = violation.target != null ? violation.target.position() : stats.center();
        BlockPos pos = new BlockPos(
                (int) Math.floor(center.x),
                (int) Math.floor(center.y),
                (int) Math.floor(center.z)
        );
        String dimension = ContraptionClusterPlatform.level(sample).dimension().location().toString();
        return ChatCompat.translatable(
                "message.createentitycontrol.cluster_blocked.location",
                pos.getX(),
                pos.getY(),
                pos.getZ(),
                dimension
        );
    }

    private static void logViolation(Set<AbstractContraptionEntity> cluster, ClusterStats stats,
                                     ClusterLimitViolation violation, long gameTime) {
        String clusterKey = createClusterKey(cluster);
        String logKey = clusterKey + "|" + violation.translationKey + "|" + Arrays.toString(violation.arguments);
        long logUntil = DIAGNOSTIC_LOG_UNTIL.getOrDefault(logKey, Long.MIN_VALUE);
        if (logUntil >= gameTime) {
            return;
        }
        DIAGNOSTIC_LOG_UNTIL.put(logKey, gameTime + LOCAL_NOTIFY_COOLDOWN);

        LOGGER.warn(
                "contraption cluster blocked: reason={} args={} clusterSize={} clusterBox={} clusterSpan={}/{}/{} totalBlocks={} stability={} target={} members={} topBlocks={}",
                violation.translationKey,
                Arrays.toString(violation.arguments),
                cluster.size(),
                formatBox(stats.minX, stats.minY, stats.minZ, stats.maxX, stats.maxY, stats.maxZ),
                stats.spanX(),
                stats.spanY(),
                stats.spanZ(),
                stats.totalBlocks,
                stats.totalStability,
                violation.target != null ? buildLongTargetDetail(violation.target, gameTime) : "cluster",
                buildMemberSummary(cluster, gameTime),
                topBlockSummary(stats.blockCounts, 8)
        );
    }

    private static String buildShortTargetDetail(AbstractContraptionEntity entity) {
        AABB box = entity.getBoundingBox();
        ContraptionSnapshot snapshot = SNAPSHOTS.get(entity.getUUID());
        String blockDetail = snapshot != null
                ? String.format(Locale.ROOT, " 内部X %d..%d 跨%d", snapshot.minBlockX, snapshot.maxBlockX, snapshot.spanX())
                : "";
        return String.format(
                Locale.ROOT,
                "实体#%d%s 盒X %.1f..%.1f 跨%.0f",
                entity.getId(),
                blockDetail,
                box.minX,
                box.maxX,
                Math.ceil(box.getXsize())
        );
    }

    private static String buildLongTargetDetail(AbstractContraptionEntity entity, long gameTime) {
        AABB box = entity.getBoundingBox();
        ContraptionSnapshot snapshot = getSnapshot(entity, gameTime);
        return String.format(
                Locale.ROOT,
                "id=%d uuid=%s class=%s pos=%.2f,%.2f,%.2f box=%s span=%d/%d/%d blocks=%d stability=%d topBlocks=%s",
                entity.getId(),
                entity.getUUID(),
                entity.getClass().getSimpleName(),
                entity.getX(),
                entity.getY(),
                entity.getZ(),
                formatBox(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ),
                Math.max(1, (int) Math.ceil(box.getXsize())),
                Math.max(1, (int) Math.ceil(box.getYsize())),
                Math.max(1, (int) Math.ceil(box.getZsize())),
                snapshot.totalBlocks,
                snapshot.totalStability,
                topBlockSummary(snapshot.blockCounts, 5)
        ) + String.format(
                Locale.ROOT,
                " blockBox=[%d,%d,%d -> %d,%d,%d] blockSpan=%d/%d/%d",
                snapshot.minBlockX,
                snapshot.minBlockY,
                snapshot.minBlockZ,
                snapshot.maxBlockX,
                snapshot.maxBlockY,
                snapshot.maxBlockZ,
                snapshot.spanX(),
                snapshot.spanY(),
                snapshot.spanZ());
    }

    private static String buildMemberSummary(Set<AbstractContraptionEntity> cluster, long gameTime) {
        List<AbstractContraptionEntity> members = new ArrayList<>(cluster);
        members.sort(Comparator.comparingInt(Entity::getId));
        List<String> summary = new ArrayList<>();
        for (int i = 0; i < members.size() && i < 8; i++) {
            AbstractContraptionEntity entity = members.get(i);
            AABB box = entity.getBoundingBox();
            ContraptionSnapshot snapshot = getSnapshot(entity, gameTime);
            summary.add(String.format(
                    Locale.ROOT,
                    "#%d@%.1f,%.1f,%.1f span=%d/%d/%d blocks=%d",
                    entity.getId(),
                    entity.getX(),
                    entity.getY(),
                    entity.getZ(),
                    Math.max(1, (int) Math.ceil(box.getXsize())),
                    Math.max(1, (int) Math.ceil(box.getYsize())),
                    Math.max(1, (int) Math.ceil(box.getZsize())),
                    snapshot.totalBlocks
            ) + String.format(
                    Locale.ROOT,
                    " blockSpan=%d/%d/%d",
                    snapshot.spanX(),
                    snapshot.spanY(),
                    snapshot.spanZ()));
        }
        if (members.size() > summary.size()) {
            summary.add("+" + (members.size() - summary.size()) + " more");
        }
        return String.join("; ", summary);
    }

    private static String formatBox(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return String.format(Locale.ROOT, "[%.2f,%.2f,%.2f -> %.2f,%.2f,%.2f]", minX, minY, minZ, maxX, maxY, maxZ);
    }

    private static String topBlockSummary(Map<String, Integer> blockCounts, int limit) {
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(blockCounts.entrySet());
        entries.sort((left, right) -> Integer.compare(right.getValue(), left.getValue()));
        List<String> result = new ArrayList<>();
        for (int i = 0; i < entries.size() && i < limit; i++) {
            Map.Entry<String, Integer> entry = entries.get(i);
            result.add(entry.getKey() + "=" + entry.getValue());
        }
        return String.join(",", result);
    }

    private static boolean isLookingAtCluster(ServerPlayer player, Set<AbstractContraptionEntity> cluster) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(64.0D));
        AABB searchBox = player.getBoundingBox().expandTowards(player.getLookAngle().scale(64.0D)).inflate(4.0D);

        for (AbstractContraptionEntity entity : cluster) {
            AABB box = entity.getBoundingBox().inflate(1.0D);
            if (!searchBox.intersects(box)) {
                continue;
            }
            if (box.clip(start, end).isPresent()) {
                return true;
            }
        }
        return false;
    }

    private static List<ServerPlayer> getReadyPlayers(MinecraftServer server) {
        List<ServerPlayer> readyPlayers = new ArrayList<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isAlive() && player.tickCount >= GLOBAL_NOTIFY_PLAYER_READY_TICKS) {
                readyPlayers.add(player);
            }
        }
        return readyPlayers;
    }

    private static Component buildNearbyPlayersComponent(ClusterStats stats, AbstractContraptionEntity sample) {
        Vec3 center = stats.center();
        AABB searchBox = new AABB(center, center).inflate(Config.contraption_cluster_global_nearby_players_radius);
        List<ServerPlayer> players = ContraptionClusterPlatform.level(sample).getEntitiesOfClass(ServerPlayer.class, searchBox, ServerPlayer::isAlive);
        if (players.isEmpty()) {
            return ChatCompat.translatable("message.createentitycontrol.cluster_blocked.global.players.none");
        }

        players.sort(Comparator.comparingDouble(a -> a.distanceToSqr(center)));
        List<String> names = new ArrayList<>();
        for (int i = 0; i < players.size() && i < 3; i++) {
            names.add(players.get(i).getGameProfile().getName());
        }
        return ChatCompat.literal(String.join(", ", names));
    }

    private record ContraptionSnapshot(Map<String, Integer> blockCounts, int totalBlocks, int totalStability,
                                       int minBlockX, int minBlockY, int minBlockZ,
                                       int maxBlockX, int maxBlockY, int maxBlockZ,
                                       long expiresAtTick) {

        private int spanX() {
            return Math.max(0, maxBlockX - minBlockX);
        }

        private int spanY() {
            return Math.max(0, maxBlockY - minBlockY);
        }

        private int spanZ() {
            return Math.max(0, maxBlockZ - minBlockZ);
        }
    }

    private record ClusterStats(Map<String, Integer> blockCounts, int totalBlocks, int totalStability, double minX,
                                double minY, double minZ, double maxX, double maxY, double maxZ) {

        private int spanX() {
            return (int) Math.ceil(maxX - minX);
        }

        private int spanY() {
            return (int) Math.ceil(maxY - minY);
        }

        private int spanZ() {
            return (int) Math.ceil(maxZ - minZ);
        }

        private Vec3 center() {
            return new Vec3((minX + maxX) / 2.0D, (minY + maxY) / 2.0D, (minZ + maxZ) / 2.0D);
        }
    }

    private record ClusterLimitViolation(String translationKey, Object[] arguments, AbstractContraptionEntity target) {
    }

    private record ClusterLimitState(boolean overLimit, long validUntilTick) {
    }
}
