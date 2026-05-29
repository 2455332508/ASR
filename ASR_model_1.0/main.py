from fastapi import FastAPI, Request

from mypack.faster_whisper.ASRProcessor import OnlineASRProcessor
from mypack.faster_whisper.ASRProcessor.SimpleASRProcessor import SimpleASRProcessor
from mypack.faster_whisper.WhisperBackend import FasterWhisperASR
from mypack.faster_whisper.whisper_online import *

import argostranslate.package
import argostranslate.translate

src_lan = "en"  # source language
tgt_lan = "zh"  # target language  -- same as source for ASR, "en" if translate task is used
def init_argos_translator(from_code="en", to_code="zh"):
    print(f"正在准备翻译引擎: {from_code} -> {to_code}...")
    argostranslate.package.update_package_index()
    available_packages = argostranslate.package.get_available_packages()
    package_to_install = next(
        filter(lambda x: x.from_code == from_code and x.to_code == to_code, available_packages), None
    )

    installed_packages = argostranslate.package.get_installed_packages()
    if not any(pkg.from_code == from_code and pkg.to_code == to_code for pkg in installed_packages):
        print("下载并安装 Argos 模型包...")
        argostranslate.package.install_from_path(package_to_install.download())
    translated_text1 = argostranslate.translate.translate("The translation engine is ready", from_code, to_code)
    translated_text2 = argostranslate.translate.translate("The translation engine is ready", from_code, to_code)
    print(translated_text2)

def get_translation(asr_output, from_code="en", to_code="zh"):
    if not asr_output:
        return ""
    if asr_output.strip():
        translated_text = argostranslate.translate.translate(asr_output, from_code, to_code)
        return translated_text
    return ""

asr = FasterWhisperASR(src_lan, "base")  # loads and wraps Whisper model
# asr.set_translate_task()
# set options:
# asr.set_translate_task()  # it will translate from lan into English
# asr.use_vad()  # set using VAD

online = OnlineASRProcessor(asr)  # create processing object with default buffer trimming option
# online = SimpleASRProcessor(asr)
msg = "Whisper is not warmed up. The first chunk processing may take longer."
warmup_file = "mypack/tests/data/samples_jfk.wav"
a = load_audio_chunk(warmup_file,0,10)
asr.transcribe(a)
print("Whisper is warmed up.")
logger.info("Whisper is warmed up.")

# # 翻译初始化 (预加载到内存)
# init_argos_translator(src_lan, tgt_lan)


# server loop

app = FastAPI()


@app.get("/")
async def root():
    return {"message": "Hello World"}

@app.get("/asrWithFile/{fileName}")
async def say_hello(fileName: str):
    asr_start = time.perf_counter()
    # filePath = "E:\\code\\bishe\\ASR_middleWare_0.1\\ASR_middleWare_0.1\\audio\\" + fileName
    filePath = "E:\\code\\bishe\\ASR_model_1.0\\mypack\\tests\\data\\samples_jfk1.wav"
    a =  load_audio_chunk(filePath, 0, 2)
    # receive new audio chunk (and e.g. wait for min_chunk_size seconds first, ...)
    online.insert_audio_chunk(a)
    online.process_iter()
    # at the end of this audio processing
    o = online.finish()
    output = o
    asr_duration = time.perf_counter() - asr_start

    tran_begin = time.perf_counter()
    # output_tran = get_translation(output)
    tran_duration = time.perf_counter() - tran_begin

    print(output)
    # print(output_tran)  # do something with the last output
    print(f"DEBUG: ASR耗时: {asr_duration:.4f}s | 翻译耗时: {tran_duration:.4f}s")
    online.init()  # refresh if you're going to re-use the object for the next audio
    # return (output, output_tran)
    return (output)

@app.post("/asrWithStream")
async def transcribe_stream(request: Request):
    asr_start = time.perf_counter()
    # 1. 直接从 HTTP Body 中读取原始字节
    body = await request.body()
    # 2. 将字节转换为 numpy 数组
    # 注意：假设 Java 端发送的是 16-bit PCM 格式（单声道，16k 采样率）
    audio_data = np.frombuffer(body, dtype=np.int16).astype(np.float32) / 32768.0
    # 3. 喂给你的 OnlineASRProcessor
    online.insert_audio_chunk(audio_data)
    online.process_iter()
    # at the end of this audio processing
    o = online.finish()
    output = o
    asr_duration = time.perf_counter() - asr_start

    print(f"DEBUG: ASR耗时: {asr_duration:.4f}s")
    text = f"原文:{output}"
    print(text)  # do something with the last output
    online.init()  # refresh if you're going to re-use the object for the next audio

    return text



# @app.post("/asrWithStream")
# async def transcribe_stream(request: Request):
#     asr_start = time.perf_counter()
#     # 1. 直接从 HTTP Body 中读取原始字节
#     body = await request.body()
#     # 2. 将字节转换为 numpy 数组
#     # 注意：假设 Java 端发送的是 16-bit PCM 格式（单声道，16k 采样率）
#     audio_data = np.frombuffer(body, dtype=np.int16).astype(np.float32) / 32768.0
#     # 3. 喂给你的 OnlineASRProcessor
#     output = online.process_chunk(audio_data)
#
#     asr_duration = time.perf_counter() - asr_start
#
#     print(f"DEBUG: ASR耗时: {asr_duration:.4f}s")
#     text = f"原文:{output}"
#     print(text)  # do something with the last output
#     return text
