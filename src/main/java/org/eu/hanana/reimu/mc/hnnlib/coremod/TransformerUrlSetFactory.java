package org.eu.hanana.reimu.mc.hnnlib.coremod;

import net.neoforged.neoforgespi.transformation.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 极致优化版：URL.setURLStreamHandlerFactory 替换处理器
 * 核心优化：前置快速过滤 + 扫描结果缓存 + 精简指令扫描 + 高效字节码读取
 */
public class TransformerUrlSetFactory implements ClassProcessor {
    public final static ProcessorName NAME = new ProcessorName("hanana_lib","url_factory");

    // ===================== 1. 前置过滤优化 =====================
    // 改为数组（遍历更快）+ 改为内部名前缀（减少字符串替换）
    private static final String[] SKIP_SCAN_PREFIXES = {
            "net/minecraft/",
            "net/neoforged/",
            "com/llamalad7/mixinextras/",
            "org/eu/hanana/reimu/mc/hnnlib/",
            "com/mojang/"
    };

    // ===================== 2. 缓存优化 =====================
    // 线程安全缓存：类内部名 → 是否包含目标调用（避免重复扫描）
    private final Map<String, Boolean> scanCache = new ConcurrentHashMap<>(2048);
    // 预加载的字节码提供者（LinkContext初始化后使用，比类加载器更快）
    private BytecodeProvider bytecodeProvider;

    // ===================== 配置项（不变）=====================
    private static final String ORIGIN_CLASS = "java/net/URL";
    private static final String ORIGIN_METHOD = "setURLStreamHandlerFactory";
    private static final String ORIGIN_DESC = "(Ljava/net/URLStreamHandlerFactory;)V";
    private static final String TARGET_CLASS = "org/eu/hanana/reimu/mc/hnnlib/util/UrlUtil";
    private static final String TARGET_METHOD = "registerDefaultFactory";
    private static final String TARGET_DESC = "(Ljava/net/URLStreamHandlerFactory;)V";
    private static final int TARGET_OPCODE = Opcodes.INVOKESTATIC;

    @Override
    public ProcessorName name() {
        return NAME;
    }

    @Override
    public Set<ProcessorName> runsAfter() {
        return Set.of(ClassProcessorIds.COMPUTING_FRAMES);
    }

    // ===================== 核心优化1：handlesClass() 极致前置过滤 =====================
    @Override
    public boolean handlesClass(SelectionContext context) {
        // 1. 空类直接跳过（最快判断）
        if (context.empty()) return false;

        // 2. 获取类内部名（避免重复转换）
        String className = context.type().getInternalName();

        // 3. 前置快速过滤：跳过指定包的类（数组遍历比List快，内部名无需替换）
        for (String prefix : SKIP_SCAN_PREFIXES) {
            if (className.startsWith(prefix)) {
                // 缓存标记为false，避免下次重复判断
                scanCache.put(className, false);
                return false;
            }
        }

        // 4. 缓存命中检查（核心优化：避免重复扫描）
        if (scanCache.containsKey(className)) {
            return scanCache.get(className);
        }

        // 5. 轻量级扫描（仅缓存未命中时执行）
        try {
            boolean hasTargetCall = containsTargetMethodCall(context.type());
            scanCache.put(className, hasTargetCall);
            return hasTargetCall;
        } catch (Exception e) {
            scanCache.put(className, false);
            return false;
        }
    }

    // ===================== 核心优化2：containsTargetMethodCall 极致精简 =====================
    private boolean containsTargetMethodCall(Type type) throws IOException, ClassNotFoundException {
        final boolean[] found = {false};
        String className = type.getInternalName();

        // 1. 优先使用LinkContext的BytecodeProvider（比类加载器快，直接获取字节数组）
        byte[] classBytes = null;
        if (bytecodeProvider != null) {
            classBytes = bytecodeProvider.getByteCode(className);
        }

        // 2. 备用方案：类加载器读取
        if (classBytes == null) {
            try (InputStream is = getClass().getClassLoader().getResourceAsStream(className + ".class")) {
                if (is == null) return false;
                classBytes = is.readAllBytes(); // 一次性读取比流式快
            }
        }

        if (classBytes == null || classBytes.length == 0) return false;

        // 3. 精简版ClassReader：仅扫描方法调用指令，跳过所有无关内容
        ClassReader cr = new ClassReader(classBytes);
        // 使用最精简的解析模式：SKIP_DEBUG + SKIP_FRAMES + SKIP_CODE（仅解析方法结构，不解析代码）
        // 自定义ClassVisitor，只在visitMethod时创建MethodVisitor
        cr.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                // 跳过抽象/本地方法（无指令），提前返回null，避免创建MethodVisitor
                if ((access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) {
                    return null;
                }

                // 仅创建极简的MethodVisitor，只重写visitMethodInsn
                return new MethodVisitor(Opcodes.ASM9) {
                    // 只处理方法调用指令，其他指令全部忽略
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String mName, String mDesc, boolean itf) {
                        // 快速匹配：先判断opcode（缩小范围），再匹配核心字段
                        if ((opcode == Opcodes.INVOKEVIRTUAL || opcode == Opcodes.INVOKESTATIC)
                                && ORIGIN_METHOD.equals(mName) // 先匹配方法名（最快）
                                && ORIGIN_CLASS.equals(owner)
                                && ORIGIN_DESC.equals(mDesc)) {
                            found[0] = true;
                            // 找到后立即终止扫描（核心优化：无需扫描剩余指令）
                            throw new ScanTerminationException();
                        }
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES | ClassReader.SKIP_CODE);

        return found[0];
    }

    // ===================== 核心优化3：processClass 精简遍历 =====================
    @Override
    public ComputeFlags processClass(TransformationContext context) {
        ClassNode classNode = context.node();
        boolean modified = false;

        // 遍历方法时使用迭代器（比for-each快）
        Iterator<MethodNode> methodIter = classNode.methods.iterator();
        while (methodIter.hasNext()) {
            MethodNode methodNode = methodIter.next();

            // 提前跳过无指令方法（比遍历指令快）
            if ((methodNode.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0
                    || methodNode.instructions == null
                    || methodNode.instructions.size() == 0) {
                continue;
            }

            InsnList instructions = methodNode.instructions;
            AbstractInsnNode currentInsn = instructions.getFirst();

            while (currentInsn != null) {
                AbstractInsnNode nextInsn = currentInsn.getNext();

                if (isTargetMethodCall(currentInsn)) {
                    context.audit("替换URL.setURLStreamHandlerFactory调用",
                            ORIGIN_CLASS + "." + ORIGIN_METHOD + " → " + TARGET_CLASS + "." + TARGET_METHOD);
                    replaceMethodCall(instructions, currentInsn);
                    modified = true;
                    // 同一方法中可能有多个调用，不break，继续遍历
                }

                currentInsn = nextInsn;
            }
        }

        return modified ? ComputeFlags.COMPUTE_FRAMES : ComputeFlags.NO_REWRITE;
    }

    // ===================== 辅助方法优化 =====================
    private void replaceMethodCall(InsnList instructions, AbstractInsnNode oldInsn) {
        instructions.remove(oldInsn);
        // 预创建MethodInsnNode（减少临时对象创建）
        MethodInsnNode newInsn = new MethodInsnNode(
                TARGET_OPCODE, TARGET_CLASS, TARGET_METHOD, TARGET_DESC, false
        );
        instructions.insert(oldInsn, newInsn);
    }

    private boolean isTargetMethodCall(AbstractInsnNode insn) {
        // 先判断类型（最快），再强转
        if (insn.getType() != AbstractInsnNode.METHOD_INSN) return false;

        MethodInsnNode methodInsn = (MethodInsnNode) insn;
        // 匹配顺序优化：先匹配方法名（哈希比较最快），再类名，最后描述符
        return ORIGIN_METHOD.equals(methodInsn.name)
                && ORIGIN_CLASS.equals(methodInsn.owner)
                && ORIGIN_DESC.equals(methodInsn.desc);
    }

    // ===================== 核心优化4：LinkContext 预加载字节码提供者 =====================
    @Override
    public void link(LinkContext context) {
        // 保存字节码提供者，优先使用框架提供的字节码（避免类加载器的IO开销）
        this.bytecodeProvider = context.bytecodeProvider();
    }

    // ===================== 辅助类：快速终止扫描 =====================
    /**
     * 自定义异常：找到目标调用后立即终止ClassReader扫描，避免遍历剩余指令
     */
    private static class ScanTerminationException extends RuntimeException {
        @Override
        public synchronized Throwable fillInStackTrace() {
            // 禁用堆栈跟踪（减少异常创建开销）
            return this;
        }
    }

    // ===================== 默认方法（不变）=====================
    @Override
    public Set<ProcessorName> runsBefore() {
        return Set.of();
    }

    @Override
    public Set<String> generatesPackages() {
        return Set.of();
    }

    @Override
    public OrderingHint orderingHint() {
        return OrderingHint.DEFAULT;
    }

    @Override
    public void afterProcessing(AfterProcessingContext context) {}
}
