package com.symbiote.client;

import com.symbiote.SymbioteMod;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.List;

/**
 * Рендерит телесные мутации: лишние руки, щупальца и паучьи ноги.
 * Цвет мутаций подстраивается под тело носителя (HostPalette)
 * или задаётся вручную командой /symbiote palette.
 */
public class SymbioteFeatureRenderer extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    private static final Identifier TEXTURE = new Identifier(SymbioteMod.MOD_ID, "textures/entity/mutation.png");

    private final ModelPart extraArmL, extraArmR;
    private final ModelPart tentacleL, tentacleR;
    private final ModelPart legFL, legFR, legBL, legBR;

    public SymbioteFeatureRenderer(LivingEntityRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> owner) {
        super(owner);
        // Лишняя пара рук за плечами
        extraArmL = limb(3.2F, 1.0F, 2.6F, -1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F);
        extraArmR = limb(-3.2F, 1.0F, 2.6F, -1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F);
        // Два щупальца из нижней части спины
        tentacleL = limb(2.0F, 9.0F, 3.0F, -1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F);
        tentacleR = limb(-2.0F, 9.0F, 3.0F, -1.0F, 0.0F, -1.0F, 2.0F, 10.0F, 2.0F);
        // Четыре паучьих ноги
        legFL = limb(2.0F, 4.0F, 3.2F, -0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 9.0F);
        legFR = limb(-2.0F, 4.0F, 3.2F, -0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 9.0F);
        legBL = limb(2.0F, 10.0F, 3.2F, -0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 9.0F);
        legBR = limb(-2.0F, 10.0F, 3.2F, -0.5F, -0.5F, -0.5F, 1.0F, 1.0F, 9.0F);
    }

    private static ModelPart limb(float px, float py, float pz, float ox, float oy, float oz, float w, float h, float d) {
        ModelPart.Cuboid cuboid = new ModelPart.Cuboid(0, 0, ox, oy, oz, w, h, d, 0.0F, 64, 64);
        ModelPart part = new ModelPart(List.of(cuboid), new HashMap<>());
        part.setPivot(px, py, pz);
        return part;
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider consumers, int light,
                       AbstractClientPlayerEntity player, float limbAngle, float limbDistance,
                       float tickDelta, float animProgress, float headYaw, float headPitch) {
        SymbioteClient.ClientSync s = SymbioteClient.SYNC.get(player.getUuid());
        if (s == null || player.isInvisible() || s.mutations.isEmpty()) return;

        int color = SymbioteClient.tintOf(s);
        float r = SymbioteClient.channel(color, 16);
        float g = SymbioteClient.channel(color, 8);
        float b = SymbioteClient.channel(color, 0);

        float time = player.age + tickDelta;
        float wave = MathHelper.sin(time * 0.1F) * 0.25F;
        // лишние руки повторяют мах настоящих рук
        float swing = MathHelper.cos(player.limbAnimator.getPos() * 0.6662F) * 1.4F * player.limbAnimator.getSpeed();
        float attackSwing = MathHelper.sin(MathHelper.sqrt(player.getAttackCooldownProgress(tickDelta)) * 3.1415927F);

        matrices.push();
        matrices.translate(0, 1.501F, 0);

        if (s.mutations.contains("extra_arms")) {
            float pitch = -0.35F + swing * 0.5F + attackSwing * -1.1F;
            renderPart(matrices, consumers, extraArmL, light, r, g, b, pitch, 0.4F, wave);
            renderPart(matrices, consumers, extraArmR, light, r, g, b, pitch, -0.4F, -wave);
        }
        if (s.mutations.contains("tentacles")) {
            renderPart(matrices, consumers, tentacleL, light, r, g, b, 0.4F + wave * 1.2F, 0.35F, 0.0F);
            renderPart(matrices, consumers, tentacleR, light, r, g, b, 0.4F - wave * 1.2F, -0.35F, 0.0F);
        }
        if (s.mutations.contains("spider_legs")) {
            float legSway = MathHelper.sin(time * 0.15F) * 0.15F;
            renderPart(matrices, consumers, legFL, light, r, g, b, -0.9F, 0.5F, legSway);
            renderPart(matrices, consumers, legFR, light, r, g, b, -0.9F, -0.5F, legSway);
            renderPart(matrices, consumers, legBL, light, r, g, b, -0.5F, 0.7F, -legSway);
            renderPart(matrices, consumers, legBR, light, r, g, b, -0.5F, -0.7F, -legSway);
        }
        matrices.pop();
    }

    private void renderPart(MatrixStack matrices, VertexConsumerProvider consumers, ModelPart part,
                            int light, float r, float g, float b, float pitch, float yaw, float roll) {
        matrices.push();
        part.resetTransform();
        part.pitch = pitch;
        part.yaw = yaw;
        part.roll = roll;
        VertexConsumer buffer = consumers.getBuffer(RenderLayer.getEntitySolid(TEXTURE));
        part.render(matrices, buffer, light, OverlayTexture.DEFAULT_UV, r, g, b, 1.0F);
        matrices.pop();
    }
}
