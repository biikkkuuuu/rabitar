import { Document, Schema, Types, model } from "mongoose";

export interface IUserSwipe extends Document {
  userId: Types.ObjectId;
  jobId: Types.ObjectId;
  action: "like" | "skip";
  swipedAt: Date;
}

const UserSwipeSchema = new Schema<IUserSwipe>(
  {
    userId: { type: Schema.Types.ObjectId, ref: "User", required: true },
    jobId: { type: Schema.Types.ObjectId, ref: "Job", required: true },
    action: { type: String, enum: ["like", "skip"], required: true },
    swipedAt: { type: Date, default: Date.now }
  },
  { collection: "user_swipes" }
);

UserSwipeSchema.index({ userId: 1, jobId: 1 }, { unique: true });
UserSwipeSchema.index({ userId: 1, action: 1, swipedAt: -1 });

export const UserSwipeModel = model<IUserSwipe>("UserSwipe", UserSwipeSchema);
