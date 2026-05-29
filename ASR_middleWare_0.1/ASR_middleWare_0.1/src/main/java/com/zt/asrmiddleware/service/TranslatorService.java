//package com.zt.asrmiddleware.service;
//
//import ai.djl.huggingface.tokenizers.Encoding;
//import ai.djl.huggingface.tokenizers.HuggingFaceTokenizer;
//import ai.djl.modality.nlp.preprocess.Tokenizer;
//import ai.djl.ndarray.NDArray;
//import ai.djl.ndarray.NDList;
//import ai.djl.translate.Batchifier;
//import ai.djl.translate.Translator;
//import ai.djl.translate.TranslatorContext;
//
//import java.io.IOException;
//import java.nio.file.Path;
//import java.nio.file.Paths;
//
//public class TranslatorService implements Translator<String, String> {
//
//    private HuggingFaceTokenizer tokenizer;
//
//    // 初始化时加载分词配置文件 tokenizer.json
//    @Override
//    public void prepare(TranslatorContext ctx) throws IOException {
//        Path path = Paths.get("model/tokenizer.json");
//        this.tokenizer = HuggingFaceTokenizer.newInstance(path);
//    }
//
//    @Override
//    public NDList processInput(TranslatorContext ctx, String input) {
//        // 1. 将文本转换为 Token ID
//        Encoding encode = tokenizer.encode(input);
//        long[] indices = encode.getIds();
//
//        // 2. 转换为模型需要的 NDArray (张量)
//        NDArray inputIds = ctx.getNDManager().create(indices);
//        // 注意：某些模型还需要 attention_mask，这里视具体模型而定
//        return new NDList(inputIds);
//    }
//
//    @Override
//    public String processOutput(TranslatorContext ctx, NDList list) {
//        // 3. 模型返回的是概率分布张量，取最大值对应的 ID
//        // 这里简化处理：假设模型直接输出 token ids (如 ONNX 导出的 seq2seq)
//        long[] outputIds = list.get(0).toLongArray();
//
//        // 4. 将 ID 解码回文本
//        return tokenizer.decode(outputIds);
//    }
//
//    @Override
//    public Batchifier getBatchifier() {
//        return Batchifier.STACK;
//    }
//}