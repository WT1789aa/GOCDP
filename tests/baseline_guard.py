"""仅豁免明确授权的局部变化；时间线、图案与非目标渲染流程仍逐字保护。"""
import re


def stable_geometry(text):
    text = re.sub(r'(public static final (?:float|int) (?:BEAM_RADIUS|BEAM_COLOR|BEAM_CORE_COLOR) = )[^;]+;',
                  r'\1本轮授权值;', text)
    if 'public final class RitualGrandSeal {' in text:
        # 仅放行较细边的等宽修正，以及法线偏移算法；实际数值由RitualGrandBandTest检查。
        text = text.replace('bands.curve(sign, 7, 0.25F);', 'bands.curve(sign, 7, 0.28F);')
        text, count = re.subn(r'    private static Point curvePoint\(int sign, float offset, float t\) \{\n.*?^    \}',
                              '    // r48授权的弧带法向等距算法', text, flags=re.S | re.M)
        assert count == 1, '弧带算法豁免必须精确限定在原curvePoint方法'
    # r49只澄清两个ceiling参数的注释；方法体、常量与图案仍逐字保护。
    text = text.replace('低空或靠近维度顶部时连续压缩落差，不把各层硬裁成同一高度。',
                        '在调用方提供的场景空间内连续调整落差；ceiling 是相对落点的视觉上界，不是维度顶部。')
    text = text.replace('阵心立体旋转光环，在低空与维度顶部连续压缩垂直幅度。',
                        '阵心立体旋转光环，在调用方提供的场景空间内连续调整垂直幅度。')
    # r51只授权旧主阵分片和小阵路径解离；原渲染顺序、巨阵和光柱仍逐字保护。
    if 'public final class RitualRenderer {' in text:
        text = text.replace('使用同一张完整主阵图集做连续顶点透明度退场，不倒放构建帧或叠放缩小阵图。',
                            '同一完整图集分片抬升、卷曲和退场；UV不变，不倒放构建或复制阵图。')
        text, count = re.subn(r'    private static void dissolvingSeal\(.*?^    \}',
                              '    // r51授权的旧阵分片方法：dissolvingSeal', text, flags=re.S | re.M)
        assert count == 1, '仅豁免指定解离方法'
        # 逐顶点实现移到独立、实际渲染共用的RitualDisintegrationRenderer，专项检查接线。
        text = re.sub(r'    private static void dissolveVertex\(.*?^    \}\n\n', '', text, flags=re.S | re.M)
        # satellitePath有普通/消散两个重载，仅替换含消散参数的重载。
        text, count = re.subn(r'    private static void satellitePath\(VertexConsumer out, Matrix4f matrix, RitualSatelliteStyle.Path path,\n'
                              r' +float reveal, float scale, float y, float alpha, int rgb, float dissolve\) \{.*?^    \}',
                              '    // r51授权的小阵逐段解离', text, flags=re.S | re.M)
        assert count == 1, '保留非解离路径及其它全部渲染方法'
    # r51只追加旧阵起辉入口，仍共用原focus世界矩阵和批次。
    text = text.replace('import cn.blockforge.generated.gocdeploygocdeploygocd.RitualDisintegration;\n', '')
    text = text.replace('                RitualDisintegration.emitOnset(age, visual.sealHeight, visual.ceiling, sink);\n', '')
    # r50中心光效只追加到原focus的同一个sink，世界变换及其它emit保持不变。
    text = text.replace('import cn.blockforge.generated.gocdeploygocdeploygocd.RitualConvergence;\n', '')
    text = text.replace('            if (focus) {\n'
                        '                RitualFocus.emit(age, visual.sealHeight, visual.ceiling, quality, sink);\n'
                        '                RitualConvergence.emitCenter(age, visual.sealHeight, quality, sink);\n'
                        '            } else RitualGrandUnfold.emit(age, quality, sink);',
                        '            if (focus) RitualFocus.emit(age, visual.sealHeight, visual.ceiling, quality, sink);\n'
                        '            else RitualGrandUnfold.emit(age, quality, sink);')
    # r50只授权旧阵退场入口、连线淡出和外层紫辉批次；其它渲染方法仍逐字保护。
    text = text.replace('        float linkFade = RitualTimeline.channelAlpha(age)\n'
                        '                * (1 - RitualDissolve.smooth(RitualDissolve.previous(age, 0)));',
                        '        float linkFade = RitualTimeline.channelAlpha(age);')
    text = text.replace('                    VertexConsumer outerGlow = BUFFERS.getBuffer(RitualRenderTypes.COLOR);\n'
                        '                    RitualRuneOrbitRenderer.outerGlow(outerGlow, pose, visual, sceneAge, farFade, event.getCamera());\n'
                        '                    BUFFERS.endBatch(RitualRenderTypes.COLOR);\n', '')
    if 'private static void drawDissolves(' in text:
        begin = text.index('        if (age > RitualTimeline.GRAND_COMPLETE_TICK && age < RitualTimeline.PREVIOUS_SEALS_END_TICK) {') if '        if (age > RitualTimeline.GRAND_COMPLETE_TICK && age < RitualTimeline.PREVIOUS_SEALS_END_TICK) {' in text else -1
        if begin >= 0:
            end = text.index('        float grand = RitualDissolve.grand(age);', begin)
            text = text[:begin] + '        // r50旧阵符文汇聚入口\n' + text[end:]
        else:
            text = text.replace('        // 旧阵不再向下落成星点：从预展开起按各阵颜色化为符文，汇入巨型阵中心。\n'
                                '        RitualRuneOrbitRenderer.convergence(out, pose, visual, age, alpha, camera);\n',
                                '        // r50旧阵符文汇聚入口\n')
    return text
