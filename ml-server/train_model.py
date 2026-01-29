import pandas as pd
import joblib
from xgboost import XGBClassifier

# 1) 데이터 로드
df = pd.read_csv("goal_failure_dataset.csv")

# 2) 입력 / 타겟 분리
y = df["is_failed"]
X = df.drop(columns=["is_failed"])

# 3) 모델 학습
model = XGBClassifier(
    n_estimators=100,
    max_depth=4,
    learning_rate=0.1,
    random_state=42,
    eval_metric="logloss"
)

model.fit(X, y)

# 4) 모델 + 컬럼 저장 (중요)
bundle = {
    "model": model,
    "columns": X.columns.tolist()
}

joblib.dump(bundle, "goal_failure_model.pkl")

print(" model saved: goal_failure_model.pkl")
