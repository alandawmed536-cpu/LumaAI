from datasets import Dataset
from transformers import AutoModelForCausalLM, AutoTokenizer, TrainingArguments, BitsAndBytesConfig
from trl import SFTTrainer
import torch

data = {"text": ["سڵاو، ناوی من ۆمایە.", "ۆن دەتوانیت یامەتیم بدەیت"]}
dataset = Dataset.from_dict(data)

model_id = "Qwen/Qwen2.5-1.5B-Instruct"
tokenizer = AutoTokenizer.from_pretrained(model_id)
tokenizer.pad_token = tokenizer.eos_token

# بەاهێنانی ۆنایی 4-بیت بۆ ەمدنەوەی ەباەی ڕام
quantization_config = BitsAndBytesConfig(
    load_in_4bit=True,
    bnb_4bit_compute_dtype=torch.float16
)

model = AutoModelForCausalLM.from_pretrained(
    model_id,
    quantization_config=quantization_config,
    device_map="auto"
)

training_args = TrainingArguments(
    output_dir="./luma-ai-tuned",
    per_device_train_batch_size=1,
    gradient_accumulation_steps=2,
    learning_rate=2e-4,
    logging_steps=1,
    max_steps=5,
    save_strategy="no",
    dataloader_pin_memory=False,
)

trainer = SFTTrainer(
    model=model,
    train_dataset=dataset,
    args=training_args,
)

print("دەست ا بە ڕاهێنانی مۆدێەە بە 4-bit...")
trainer.train()
print("ڕاهێنان تەواو بوو!")
