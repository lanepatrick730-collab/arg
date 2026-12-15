package com.argmod.client;

import com.argmod.ArgHorrorMod;
import com.argmod.WatcherPose;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Tall, thin, pale thing. ~2.6 blocks tall, arms that reach the floor, a jaw full of teeth.
 * Every pose is just a set of rotations in setupAnim(), so they are easy to tweak.
 */
public class WatcherModel extends EntityModel<WatcherRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ArgHorrorMod.id("watcher"), "main");
    private static final float PI = (float) Math.PI;

    private final ModelPart rig, body, head, jaw, la, lf, ra, rf, ll, rl;
    private final List<ModelPart> all;

    public WatcherModel(ModelPart root) {
        super(root);
        rig = root.getChild("rig");
        ll = rig.getChild("ll");
        rl = rig.getChild("rl");
        body = rig.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        la = body.getChild("la");
        lf = la.getChild("lf");
        ra = body.getChild("ra");
        rf = ra.getChild("rf");
        all = List.of(rig, body, head, jaw, la, lf, ra, rf, ll, rl);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // "rig" pivots at the feet; y=24 is ground level in entity-model space.
        PartDefinition rig = root.addOrReplaceChild("rig", CubeListBuilder.create(), PartPose.offset(0, 24, 0));

        CubeListBuilder leg = CubeListBuilder.create().texOffs(50, 0).addBox(-1.5f, 0, -1.5f, 3, 18, 3);
        rig.addOrReplaceChild("ll", leg, PartPose.offset(2, -18, 0));
        rig.addOrReplaceChild("rl", leg, PartPose.offset(-2, -18, 0));

        PartDefinition body = rig.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 16).addBox(-4, -14, -2, 8, 14, 4),
                PartPose.offset(0, -18, 0));

        // Head: upper skull + a separate jaw so the mouth can open. Teeth are thin cubes.
        CubeListBuilder skull = CubeListBuilder.create().texOffs(0, 0).addBox(-3, -9, -3, 6, 6, 6);
        for (int i = 0; i < 7; i++) skull.texOffs(100, 100).addBox(-2.4f + i * 0.8f, -3, -3.4f, 0.7f, 2.2f, 0.7f);
        skull.texOffs(100, 100).addBox(-2.9f, -3, -3.2f, 0.9f, 3.6f, 0.9f); // fangs
        skull.texOffs(100, 100).addBox(2.0f, -3, -3.2f, 0.9f, 3.6f, 0.9f);
        PartDefinition head = body.addOrReplaceChild("head", skull, PartPose.offset(0, -14, 0));

        CubeListBuilder jawBox = CubeListBuilder.create().texOffs(0, 12).addBox(-2.5f, 0, -5.5f, 5, 3, 6);
        for (int i = 0; i < 6; i++) jawBox.texOffs(100, 100).addBox(-2.2f + i * 0.9f, -1.8f, -5.3f, 0.7f, 2, 0.7f);
        head.addOrReplaceChild("jaw", jawBox, PartPose.offset(0, -3, 2.5f));

        // Arms: 12 upper + 12 forearm + hand and claws = reaches the floor when hanging.
        addArm(body, "la", "lf", 5.5f);
        addArm(body, "ra", "rf", -5.5f);

        return LayerDefinition.create(mesh, 128, 128);
    }

    private static void addArm(PartDefinition body, String upper, String fore, float x) {
        PartDefinition up = body.addOrReplaceChild(upper,
                CubeListBuilder.create().texOffs(30, 0).addBox(-1, 0, -1, 2, 12, 2),
                PartPose.offset(x, -12, 0));
        CubeListBuilder f = CubeListBuilder.create().texOffs(40, 0).addBox(-1, 0, -1, 2, 12, 2)
                .texOffs(30, 0).addBox(-1.5f, 12, -1, 3, 3, 2);
        for (int i = 0; i < 4; i++) f.texOffs(100, 90).addBox(-1.5f + i * 0.9f, 15, -0.5f, 0.6f, 4.5f, 0.6f);
        up.addOrReplaceChild(fore, f, PartPose.offset(0, 12, 0));
    }

    @Override
    public void setupAnim(WatcherRenderState s) {
        super.setupAnim(s);
        for (ModelPart p : all) p.resetPose();

        float t = s.ageInTicks;
        float br = Mth.sin(t * 0.08f);
        float c = Mth.sin(t * 0.25f);
        float trackY = Mth.clamp(s.yRot, -45f, 45f) * Mth.DEG_TO_RAD;
        float trackX = Mth.clamp(s.xRot, -30f, 30f) * Mth.DEG_TO_RAD;
        WatcherPose pose = WatcherPose.byOrdinal(s.pose);
        boolean track = true;

        switch (pose) {
            case STANDING_TILT -> {
                head.zRot = 0.5f; head.xRot = 0.1f;
                jaw.xRot = 0.25f + 0.05f * br;
                la.zRot = -0.05f; ra.zRot = 0.05f;
                lf.xRot = -0.1f; rf.xRot = -0.1f;
            }
            case PEEK_LEFT, PEEK_RIGHT -> {
                float sg = pose == WatcherPose.PEEK_LEFT ? 1f : -1f;
                rig.zRot = 0.32f * sg;
                body.yRot = -0.5f * sg;
                head.yRot = 0.9f * sg; head.zRot = 0.35f * sg;
                jaw.xRot = 0.1f;
                ModelPart arm = sg > 0 ? la : ra, fore = sg > 0 ? lf : rf;
                arm.zRot = -1.2f * sg; arm.xRot = -0.6f; fore.xRot = -0.9f;
                track = false;
            }
            case CRAWLING, CEILING_CRAWL -> {
                rig.xRot = 1.35f; rig.y = 17;
                la.xRot = -2.4f + 0.5f * c; ra.xRot = -2.4f - 0.5f * c;
                lf.xRot = -0.3f - 0.3f * c; rf.xRot = -0.3f + 0.3f * c;
                ll.xRot = -0.4f - 0.3f * c; rl.xRot = -0.4f + 0.3f * c;
                ll.zRot = -0.3f; rl.zRot = 0.3f;
                head.xRot = -1.2f; head.zRot = 0.35f;
                jaw.xRot = 0.5f + 0.1f * br;
            }
            case CEILING_HANG -> {
                la.xRot = PI - 0.2f; ra.xRot = PI + 0.2f;
                la.zRot = -0.25f; ra.zRot = 0.25f;
                head.zRot = 0.4f;
                jaw.xRot = 0.9f;
            }
            case HUNCHED_STARE -> {
                body.xRot = 0.55f + 0.03f * br;
                head.xRot = -0.6f; head.zRot = 0.25f;
                la.xRot = -0.2f; ra.xRot = -0.2f;
                lf.xRot = -0.4f; rf.xRot = -0.4f;
                jaw.xRot = 0.6f;
            }
            case ARMS_UP -> {
                la.zRot = -2.8f + 0.05f * Mth.sin(t * 1.7f);
                ra.zRot = 2.8f - 0.05f * Mth.sin(t * 1.7f);
                head.xRot = -0.6f;
                jaw.xRot = 1.0f;
            }
            case CRAB_WALK -> {
                rig.xRot = -1.2f; rig.y = 12;
                la.xRot = 2.25f; ra.xRot = 2.25f;
                la.zRot = -0.4f; ra.zRot = 0.4f;
                ll.xRot = 1.2f; rl.xRot = 1.2f;
                head.xRot = 1.0f; head.zRot = 0.3f;
                jaw.xRot = 0.6f;
            }
            case SITTING -> {
                rig.y = 40;
                ll.xRot = -1.57f; rl.xRot = -1.57f;
                body.xRot = 0.3f;
                head.xRot = -0.2f; head.zRot = 0.6f;
                la.xRot = -0.9f; ra.xRot = -0.9f;
                lf.xRot = -0.8f; rf.xRot = -0.8f;
                jaw.xRot = 0.3f;
            }
            case LYING -> {
                rig.xRot = 1.57f; rig.y = 22;
                head.yRot = PI; head.xRot = 0.3f;
                jaw.xRot = 1.2f + 0.15f * Mth.sin(t * 2.0f);
                la.zRot = -0.1f + 0.05f * Mth.sin(t * 0.9f);
                ra.zRot = 0.1f - 0.05f * Mth.sin(t * 1.1f);
                track = false;
            }
            case DOORWAY -> {
                la.zRot = -1.8f; ra.zRot = 1.8f;
                ll.zRot = -0.35f; rl.zRot = 0.35f;
                head.xRot = 0.5f; head.zRot = 0.2f;
                jaw.xRot = 0.5f;
            }
            case KNEELING -> {
                rig.y = 40;
                ll.xRot = 1.5f; rl.xRot = 1.5f;
                body.xRot = 0.2f;
                head.xRot = 0.6f;
                la.xRot = -1.6f; ra.xRot = -1.6f;
                lf.xRot = -2.0f; rf.xRot = -2.0f;
                jaw.xRot = 0.3f + 0.2f * Mth.sin(t * 3f);
                track = false;
            }
            case BROKEN_NECK -> {
                head.xRot = -2.9f; head.zRot = 0.2f;
                jaw.xRot = 1.1f;
                la.zRot = -0.1f; ra.zRot = 0.1f;
                track = false;
            }
            case CONTORTED -> {
                rig.zRot = 0.3f;
                body.yRot = 1.2f; body.zRot = -0.3f;
                head.yRot = -2.2f; head.zRot = 0.8f;
                la.xRot = -2.4f; la.zRot = 1.0f; lf.xRot = -2.0f;
                ra.xRot = 0.8f; ra.zRot = -1.5f;
                ll.xRot = 0.6f; rl.xRot = -0.8f;
                jaw.xRot = 0.8f;
                track = false;
            }
            case FETAL -> {
                rig.zRot = 1.57f; rig.y = 22;
                ll.xRot = -1.7f; rl.xRot = -1.7f;
                la.xRot = -1.2f; ra.xRot = -1.2f;
                lf.xRot = -2.0f; rf.xRot = -2.0f;
                head.zRot = 0.2f;
                jaw.xRot = 0.15f;
                track = false;
            }
        }

        if (track) { head.yRot += trackY; head.xRot += trackX; }
        // small nervous twitch on every pose
        if (((int) t) % 37 < 3) head.zRot += Mth.sin(t * 2.5f) * 0.08f;
        if (((int) t) % 53 < 2) jaw.xRot += 0.15f;
    }
}
