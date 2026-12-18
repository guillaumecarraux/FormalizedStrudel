Require Import Reals.
Open Scope R_scope.
Require Import Lra.
Require Import Lia.
Require Import Ensembles.
Require Import Relations.

Require Import List.
Import ListNotations.

Inductive Sound :=
| bd
| hh
| sn.

Inductive Beat :=
| silence : Beat
| single : Sound -> Beat
| sublist : list Beat -> Beat.

(* We need a custom inductive pattern on Beat, to propagate to the children *)
Fixpoint Beat_custom_ind (P: Beat -> Prop)
  (Hs : P silence) (Hb : forall so, P (single so))
  (Hl: forall l, Forall P l -> P (sublist l))
  (b : Beat) : P b :=
  match b with 
  | silence => Hs
  | single so => Hb so
  | sublist l => 
    Hl l ((fix go l : Forall P l :=
      match l with
      | [] => @Forall_nil _ _
      | x :: xs => @Forall_cons _ _ _ _ (Beat_custom_ind P Hs Hb Hl x) (go xs)
      end) l)
  end.

Record event := { sound : Sound; start : R; duration : R }.

Definition mk_ev (so : Sound) (st du : R) : event := {| sound := so; start := st; duration := du;|}.

Definition EventSet := Ensemble event.
Definition noEvent : EventSet := Empty_set event.
Definition singleton (e: event) : EventSet := Singleton event e.

(*changes an event start and duration *)
Definition move (st du : R) (e : event) : event :=
  mk_ev (sound e) (st + du * start e) (du * duration e).

Definition linearTransform (shift stretch: R) (st: EventSet) : EventSet :=
  fun e => exists e0, st e0 /\ e = move shift stretch e0.

(* Denotational Semantics*)

Fixpoint denot_b (b : Beat) : EventSet :=
  match b with
  | silence => noEvent
  | single so =>
      singleton (mk_ev so 0 1)
  | sublist l => 
    (fix go (l : list Beat) (idx n : nat) : EventSet :=
      match l with
      | [] => noEvent
      | b' :: tl => Union event
        (linearTransform (INR idx / INR n) (1 / INR n) (denot_b b'))
        (go tl (S idx) n)
      end) l 0%nat (length l)
  end.

(* Below, we make denotational semantics cleaner by replacing the inner fixpoint with a helper.
   We need to keep the original definition in denot_b; otherwise Rocq cannot prove denot_b's termination. *)
Fixpoint denList (l : list Beat) (idx n : nat) : EventSet :=
(*same body as in denot_b*)
  match l with
  | [] => noEvent
  | b :: tl => Union event
    (linearTransform (INR idx / INR n) (1 / INR n) (denot_b b))
    (denList tl (S idx) n)
  end.

Lemma den_sublist : forall l,
  denot_b (sublist l) = denList l 0%nat (length l).
Proof. 
  simpl.
  unfold denList.
  intro l.
  generalize 0%nat as idx. generalize (length l) as n.
  induction l; intros n idx; simpl.
  - reflexivity.
  - f_equal.
Qed.  

Compute (denot_b (single hh)). 

(* Operational scheduler: *)

Definition Schedule := list event.
Definition PendingWork := list (Beat * R * R)%type.

(*unpack one layer of children*)
Fixpoint children (l : list Beat) (st du : R) : PendingWork :=
  match l with
  | [] => []
  | b :: tl => (b, st, du) :: children tl (st + du) du
  end.

Inductive step : (PendingWork * Schedule) -> (PendingWork * Schedule) -> Prop :=
| StepSilence: forall W T st du,
  step ((silence, st, du) :: W, T) (W,T)
| StepSound: forall W T so st du,
  step ((single so, st, du) :: W, T) (W, (mk_ev so st du) :: T)
| StepSub : forall l W T st du,
    step ((sublist l, st, du) :: W, T) (* add all children of sublist to worklist*)
         (children l st (du / INR (length l)) ++ W, T).

Notation "'step*'" := (clos_refl_trans (PendingWork * Schedule)%type step).

Lemma move_id : forall so st du,
  move st du (mk_ev so 0 1) = mk_ev so st du.
Proof.
  unfold move, mk_ev.
  intros. f_equal; simpl; ring.
Qed.


Lemma lt_noEvent : forall st du e, linearTransform st du noEvent e <-> False.
Proof.
  intros.
  unfold linearTransform.
  split; intros; [|contradiction].
  do 2 destruct H.
  inversion H.
Qed.



Lemma lt_union : forall st du A B e,
  linearTransform st du (Union event A B) e <->
  linearTransform st du A e \/ linearTransform st du B e.
Proof.
  intros.
  unfold linearTransform.
  split; intros; firstorder.
  - inversion H; [left | right]; firstorder.
  - exists x; firstorder. apply Union_introl. apply H.
  - exists x; firstorder. apply Union_intror. apply H.
Qed.


Lemma lt_compose : forall st du st' du' A e,
  linearTransform st du (linearTransform st' du' A) e <->
  linearTransform (st + du * st') (du * du') A e.
Proof.
  intros.
  destruct e.
  unfold linearTransform, move, mk_ev.
  split; simpl; intros.
  - firstorder. inversion H0; subst. clear H0.
    exists x0. split; [assumption|].
    simpl.
    f_equal; ring.
  - firstorder. inversion H0; subst; clear H0.
    exists (mk_ev (sound x) (st' + du' * start x) (du' * duration x)).
    split.
    exists x.
    split;[assumption|].
    unfold mk_ev.
    f_equal; ring.
    unfold mk_ev.
    f_equal; simpl; ring.
Qed.
    

Lemma lt_singleton : forall st du e0 e,
  linearTransform st du (singleton e0) e <-> e = move st du e0.
Proof.
  intros.
  unfold linearTransform.
  split; firstorder.
  inversion H. firstorder.
Qed. 


Lemma lt_id : forall A e, linearTransform 0 1 A e <-> A e.
Proof.
  intros.
  unfold linearTransform.
  split; firstorder.
  - unfold move, mk_ev in H0.
    assert (x=e).
    rewrite H0. destruct x. simpl. f_equal; ring.
    congruence.
  - exists e. split; [assumption|].
    unfold move, mk_ev. 
    destruct e. simpl. f_equal; ring.
Qed.

Lemma step_frame : forall W T W' T' W2,
  step* (W, T) (W', T') -> step* (W ++ W2, T) (W' ++ W2, T').
Proof.  
  intros.
  remember (W, T) as x eqn:Ex.
  remember (W', T') as y eqn:Ey.
  revert W T W' T' Ex Ey.
  induction H; intros; subst.
  - apply rt_step. inversion H; subst; simpl; try constructor.
    rewrite <- app_assoc.
    constructor.
  - inversion Ey. subst.
    apply rt_refl.
  - destruct y.
    eapply rt_trans .
    + eapply IHclos_refl_trans1; firstorder.
    + eapply IHclos_refl_trans2; firstorder.
Qed.

Lemma cons_to_app {A: Type} (hd : A) (tl: list A): 
  hd :: tl = [hd] ++ tl.
Proof.
  reflexivity.
Qed.

Lemma run_children : forall l,
  Forall (fun b => forall (st du : R) (T0 : Schedule), exists T,
    step* ([(b, st, du)], T0) ([], T) /\
    forall e, In e T <-> In e T0 \/ linearTransform st du (denot_b b) e) l ->
  forall (idx n : nat) (st du o : R) (T0 : Schedule),
    o = st + INR idx * (du / INR n) ->
    exists T,
      step* (children l o (du / INR n), T0) ([], T) /\
      forall e, In e T <-> In e T0 \/ linearTransform st du (denList l idx n) e.
Proof. 
  induction l; simpl; intros.
  - exists T0. split.
    + apply rt_refl.
    + firstorder.
  - inversion H; subst; clear H.
    specialize (H3 (st + INR idx * (du / INR n)) (du / INR n) T0).
    destruct H3 as [T1 [Ha Hb]].
    pose proof (IHl H4 (S idx) n st du _ T1 eq_refl) as H5.
    destruct H5 as [T2 [H5 H6]].
    assert (st + INR (S idx) * (du / INR n) = st + INR idx * (du / INR n) + du / INR n) as Halg.
    {
      rewrite S_INR. ring.
    }
    rewrite <- Halg. clear Halg.
    eexists.
    split.
    + eapply rt_trans.
      * rewrite cons_to_app.
        apply step_frame.
        apply Ha.
      * apply H5.
    + intros.
      rewrite lt_union.
      rewrite lt_compose.
      rewrite H6.
      rewrite Hb.
      replace (st + du * (INR idx / INR n)) with (st + INR idx * (du / INR n)) by (unfold Rdiv; ring).
      replace (du * (1 / INR n)) with (du / INR n) by (unfold Rdiv; ring).
      tauto.
Qed.



Lemma sound_gen : forall (b : Beat) (st du : R) (T0 : Schedule), exists T,
  step* ([(b, st, du)], T0) ([], T) /\
  forall e, In e T <-> In e T0 \/ linearTransform st du (denot_b b) e.
Proof.  
  intro b.
  induction b using Beat_custom_ind; simpl; intros.
  - exists T0. split.
    + apply rt_step. constructor.
    + firstorder.
  - exists (cons (mk_ev so st du) T0).
    split.
    + apply rt_step. apply StepSound.
    + intros. 
      rewrite lt_singleton.
      simpl.
      rewrite move_id.
      firstorder.
  - pose proof (run_children l H 0 (length l) st du _ T0 eq_refl) as Hchildren.
    destruct Hchildren.
    destruct H0. simpl in H0. rewrite Rmult_0_l in H0. rewrite Rplus_0_r in H0.
    exists x.
    split.
    eapply rt_trans.
    apply rt_step.
    apply StepSub.
    rewrite app_nil_r.
    eapply H0.
    apply H1.
Qed.


(* Main result (for this file): Both semantics for Beats are equivalent. *)
Theorem beatSound : forall b, exists T,
  step* ([(b, 0, 1)], []) ([], T) /\
  forall e, denot_b b e <-> In e T.
Proof. 
  intros b.
  pose proof (sound_gen b 0 1 []) as H.
  destruct H.
  destruct H.
  exists x.
  split.
  - apply H.
  - intros. rewrite H0. simpl. rewrite lt_id. firstorder.
Qed.


